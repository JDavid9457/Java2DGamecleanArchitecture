package domain.usecase.entity;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Random;
import java.util.function.Predicate;
import java.util.function.Supplier;

import domain.model.character.Gauge;
import domain.model.character.Inventory;
import domain.model.entity.EntityType;
import domain.model.entity.ParticleStyle;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.TileLocation;
import domain.model.game.gateway.GameEvents;
import domain.model.geometry.Direction;
import domain.model.geometry.Velocity;
import domain.model.item.Muzzle;
import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.gateway.Surroundings;
import domain.usecase.item.ItemUseCase;
import domain.usecase.object.WorldObjectUseCase;

/**
 * Base class of everything that lives or moves in the world: player, NPCs,
 * monsters, projectiles, particles and interactive tiles.
 *
 * It holds the data and the behavior (moving, colliding, animating).
 * It does NOT draw itself: drawing lives in infrastructure.drivenadapters.render.
 */
public class EntityUseCase extends WorldObjectUseCase {

    protected static final Random RANDOM = new Random();

    // An NPC or monster picks a new random direction every 2 seconds
    private static final int WALK_ANIMATION_FRAMES = 26;
    private static final int INVINCIBLE_FRAMES = 40;
    // Each blink of the dying animation lasts 5 frames; 8 blinks in total
    public static final int DYING_BLINK_FRAMES = 5;
    /** Frames it blinks before it disappears. */
    public static final int DYING_TOTAL_FRAMES = DYING_BLINK_FRAMES * 8;
    public static final int SHOT_COOLDOWN_FRAMES = 30;

    // The four particles thrown when something breaks or is hit
    private static final Velocity[] PARTICLE_VELOCITIES = {
            new Velocity(-2, -1), new Velocity(2, -1), new Velocity(-2, 1), new Velocity(2, 1) };

    // Walking animation: every character alternates between two frames
    public static final int FIRST_FRAME = 1;
    public static final int SECOND_FRAME = 2;

    protected Surroundings game;

    private final EntityLookUseCase look = new EntityLookUseCase();
    private final RecoveryUseCase recoveryUseCase = new RecoveryUseCase();
    private final PushBackUseCase pushBackUseCase = new PushBackUseCase(this);
    private final ContactUseCase contactUseCase;
    private final ShotLauncherUseCase launcher;
    private final PathWalkerUseCase pathWalkerUseCase;
    private final WanderingUseCase wanderingUseCase;
    protected Supplier<List<String>> dialogues = List::of;

    // STATE
    protected Direction direction = Direction.DOWN;
    protected int spriteFrame = FIRST_FRAME;
    int dialogueIndex = 0;
    protected boolean collisionOn = false;
    protected boolean attacking = false;
    // Set by setAction() to stay where it is this frame (for example, to aim)
    protected boolean standStill;
    protected boolean alive = true;
    protected boolean dying = false;

    // COUNTER
    protected int spriteCounter = 0;
    protected int dyingCounter = 0;
    // Knocked out (parry, stone) or dizzy (bottle) for a while
    private final DazeUseCase dazeUseCase = new DazeUseCase();
    private final SpeechUseCase speechUseCase = new SpeechUseCase();

    // CHARACTER ATTRIBUTES
    protected int defaultSpeed;
    protected int speed;
    private final Gauge life = new Gauge(0);
    private final Gauge mana = new Gauge(0);
    protected int level;
    protected int strength;
    protected int dexterity;
    protected int attack;
    protected int defense;
    protected int exp;
    protected int nextLevelExp;
    protected ProjectileUseCase projectile;

    // ITEM ATTRIBUTES
    public static final int MAX_INVENTORY_SIZE = 20;
    private final Inventory<ItemUseCase> inventory = new Inventory<>(MAX_INVENTORY_SIZE);
    protected int useCost;
    protected int knockBackPower = 0;

    // TYPE
    protected EntityType type;

    public EntityUseCase(Surroundings game) {
        this.game = game;
        this.pathWalkerUseCase = new PathWalkerUseCase(this, game);
        this.wanderingUseCase = new WanderingUseCase(this, game);
        this.contactUseCase = new ContactUseCase(this, game);
        this.launcher = new ShotLauncherUseCase(this, game);
    }

    /** @return its pictures, for whoever dresses it, never null */
    protected EntityLookUseCase look() {
        return look;
    }

    /** @return what follows a hit, never null */
    protected RecoveryUseCase recovery() {
        return recoveryUseCase;
    }

    /** @return attack power, weapon included */
    public int attack() {
        return attack;
    }

    /** @return defense power, shield included */
    public int defense() {
        return defense;
    }

    /** @return experience it has, or gives to the player when it is killed (monsters) */
    public int exp() {
        return exp;
    }

    /** @return frames since it started dying; 0 while alive */
    public int dyingCounter() {
        return dyingCounter;
    }

    /** Life points; for an interactive tile, the hits it can still take. */
    public Gauge life() {
        return life;
    }

    /** Mana points, spent on spells. */
    public Gauge mana() {
        return mana;
    }

    /** What it carries (for a merchant, what it sells). */
    public Inventory<ItemUseCase> inventory() {
        return inventory;
    }

    /** True if the item is in hand; only the player equips items. */
    public boolean isEquipped(ItemUseCase itemUseCase) {
        return false;
    }

    /** Where to report what happens (messages, dialogues, sounds); see {@link GameEvents}. */
    protected GameEvents events() {
        return game.events();
    }

    /**
     * Makes a sound where it stands: the farther the player is, the quieter they hear it.
     *
     * @param sound not null
     */
    public void emitSound(SoundId sound) {
        double pixels = Math.hypot(game.player().worldX() - (double) worldX, game.player().worldY() - (double) worldY);
        events().playSoundFrom(sound, pixels / game.dimensions().tileSize());
    }

    // ------------------------------------------------------------------
    // State, as the others see it and change it
    // ------------------------------------------------------------------

    /** @return what kind of thing it is; null for tiles and particles */
    public EntityType type() {
        return type;
    }

    /** @return where it faces */
    public Direction direction() {
        return direction;
    }

    /**
     * Turns to face that way.
     *
     * @param direction not null
     */
    public void face(Direction direction) {
        this.direction = Objects.requireNonNull(direction, "direction");
    }

    /** @return pixels it moves each frame */
    public int speed() {
        return speed;
    }

    /** @return what it throws or shoots; null if nothing */
    public ProjectileUseCase projectile() {
        return projectile;
    }

    /** @return true if something stops its next step */
    public boolean isBlocked() {
        return collisionOn;
    }

    /** Something stops its next step. */
    public void block() {
        collisionOn = true;
    }

    /** @return true while it has just been hit and cannot be hurt again */
    public boolean isInvincible() {
        return recoveryUseCase.isActive();
    }

    /** It has just been hit: for a moment it cannot be hurt again. */
    public void becomeInvincible() {
        recoveryUseCase.start();
    }

    /** It can be hurt again right now. */
    public void endInvincibility() {
        recoveryUseCase.end();
    }

    /** @return true while it swings, shoots or aims */
    public boolean isAttacking() {
        return attacking;
    }

    /** @return false once it has to be taken off the map */
    public boolean isAlive() {
        return alive;
    }

    /** It is taken off the map at once, without dying first (a projectile that hits something). */
    public void vanish() {
        alive = false;
    }

    /** @return true while it blinks before disappearing */
    public boolean isDying() {
        return dying;
    }

    /** @return true if it is not drawn now: the dark half of its blinking while it dies */
    public boolean isUnseen() {
        return dying && blinksOffAt(dyingCounter);
    }

    /**
     * @param dyingFrame frames since it began to die, &gt;= 1
     * @return true if something that dies blinking is not seen in that frame
     */
    public static boolean blinksOffAt(int dyingFrame) {
        return (dyingFrame - 1) / DYING_BLINK_FRAMES % 2 == 0;
    }

    /** It has no life left: it blinks for a moment and then disappears. */
    public void startDying() {
        dying = true;
    }

    /** @return true if its health bar is shown now */
    public boolean isHealthBarVisible() {
        return recoveryUseCase.isHealthBarVisible();
    }

    /** @return true while it is being pushed back */
    public boolean isPushedBack() {
        return pushBackUseCase.isActive();
    }

    /**
     * A hit pushes it back, faster than it walks, for a moment.
     *
     * @param towards where it is pushed, not null
     * @param power   how much faster than its own speed, in pixels a frame
     */
    public void pushBack(Direction towards, int power) {
        pushBackUseCase.start(towards, power);
    }

    // ------------------------------------------------------------------
    // Hooks that subclasses override
    // ------------------------------------------------------------------

    /** Decides where to go this frame (AI). */
    public void setAction() {
    }

    /** Reaction after being hit by the player. */
    public void damageReaction() {
    }

    /**
     * The player's weapon or shot reaches it, just before its life goes down.
     * Here it only decides what else happens to its body; by default nothing.
     *
     * @param impactUseCase which way it comes, not null
     * @param strength      how hard, before its defense, &gt;= 0
     */
    public void struck(ImpactUseCase impactUseCase, int strength) {
        // Most of them hold together
    }

    /** @return what it says out loud, shown in a bubble over its head; never null */
    public SpeechUseCase speech() {
        return speechUseCase;
    }

    /**
     * @return true if it stays out in the open at night; the others are gone
     *         from the world map while it is dark. Only zombies do
     */
    public boolean comesOutAtNight() {
        return false;
    }

    /** @return true if its touch hurts the player; a monster that is under control does not */
    public boolean isHostile() {
        return true;
    }

    /** @return true if the player's shots hit it instead of flying past; by default, only its enemies */
    public boolean canBeShot() {
        return isHostile();
    }

    /**
     * @param here where it is, not null
     * @param next where its next step would take it, not null
     * @return true if it never goes there because it is out of the place where it lives; by default, it goes anywhere
     */
    public boolean leavesItsGround(GridPoint here, GridPoint next) {
        return false;
    }

    /** @return true if it is an animal: the robots of the player leave them alone */
    public boolean isAnimal() {
        return false;
    }

    /** @return true if it fights for the player: what it shoots hurts monsters, not them */
    public boolean isOnPlayersSide() {
        return false;
    }

    /**
     * The player has just fired a gun. By default nobody minds.
     *
     * @param tiles from how far it is heard, &gt;= 0
     */
    public void hearShot(int tiles) {
        // Only who hunts the player comes to see
    }

    /** @return false if running into it does no harm, even if it is an enemy */
    public boolean hurtsWhoeverItTouches() {
        return true;
    }

    /** @return true if it also attacks the robots on the player's side; a zombie only wants the living */
    public boolean attacksMachines() {
        return true;
    }

    /** @return true if it goes with the player when they go to another map */
    public boolean followsPlayer() {
        return false;
    }

    /** @return true if it can swim: water does not stop it. Only the player can */
    public boolean canSwim() {
        return false;
    }

    /**
     * Its touch or its projectile has just hurt the player (the shield did not
     * stop it). Nothing more happens by default; a bandit steals.
     *
     * @param playerUseCase the player that was hurt, not null
     */
    public void landedHitOn(PlayerUseCase playerUseCase) {
        // Only the hurt
    }

    /** Item left behind when this monster dies. */
    public void dropLoot() {
    }

    /** Look of the particles this entity throws, or null if it throws none. */
    public ParticleStyle getParticleStyle() {
        return null;
    }

    // ------------------------------------------------------------------
    // Update (called once per frame)
    // ------------------------------------------------------------------

    public void update() {
        speechUseCase.tick();
        if (pushBackUseCase.isActive()) {
            pushBackUseCase.update();
        } else if (dazeUseCase.isDazed()) {
            // Knocked out or dizzy, it stays where it is, without even moving its legs
            dazeUseCase.tick();
        } else {
            setAction();
            checkCollision();
            boolean moves = !collisionOn && !standStill;
            if (moves) {
                moveForward(direction);
            }
            look.advance(moves ? speed : 0);
            standStill = false;
        }

        if (!dazeUseCase.isDazed()) {
            animateWalk(WALK_ANIMATION_FRAMES);
        }
        recoveryUseCase.tick(INVINCIBLE_FRAMES);
        recoveryUseCase.tickHealthBar();
        launcher.tick();
    }

    /**
     * Knocks it out: it does not move, attack or throw anything for a while
     * (after being pushed back, if it was).
     *
     * @param frames how long, &gt;= 0
     * @throws IllegalArgumentException if frames is negative
     */
    public void stun(int frames) {
        dazeUseCase.knockOut(frames);
    }

    /**
     * Makes it dizzy: like a stone's knock out, it stands still and does not
     * attack or throw anything for a while; only its look is different.
     *
     * @param frames how long, &gt;= 0
     * @throws IllegalArgumentException if frames is negative
     */
    public void makeDizzy(int frames) {
        dazeUseCase.makeDizzy(frames);
    }

    /** @return true while knocked out (parry, stone) */
    public boolean isStunned() {
        return dazeUseCase.kind() == DazeUseCase.Kind.KNOCKED_OUT;
    }

    /** @return true while knocked out or dizzy: it cannot attack */
    public boolean isDazed() {
        return dazeUseCase.isDazed();
    }

    /** @return how it is dazed now, for drawing stars or a spiral over its head */
    public DazeUseCase.Kind dazeKind() {
        return dazeUseCase.kind();
    }

    /** Called every frame while {@link #dying}: after the blinking ends the entity is removed. */
    public void updateDying() {
        dyingCounter++;
        if (dyingCounter > DYING_TOTAL_FRAMES) {
            alive = false;
        }
    }

    /** Moves {@link #speed} pixels in the given direction. */
    protected void moveForward(Direction moveDirection) {
        worldX += moveDirection.dx() * speed;
        worldY += moveDirection.dy() * speed;
    }

    /** Alternates between walking frame 1 and 2 every {@code frames} frames. */
    protected void animateWalk(int frames) {
        spriteCounter++;
        if (spriteCounter > frames) {
            spriteFrame = spriteFrame == FIRST_FRAME ? SECOND_FRAME : FIRST_FRAME;
            spriteCounter = 0;
        }
    }

    // ------------------------------------------------------------------
    // Behaviors shared by NPCs and monsters
    // ------------------------------------------------------------------

    /** Walks about, changing its way every 2 seconds, or as soon as it has bumped into something. */
    protected void wanderRandomly() {
        wanderingUseCase.step(this::chooseWay);
    }

    /** It goes on the way it faces now, for a while, before wandering another way. */
    protected void keepGoing() {
        wanderingUseCase.startAgain();
    }

    /**
     * @param open the ways it could wander now, at least one
     * @return the one it takes; by default, any of them
     */
    protected Direction chooseWay(List<Direction> open) {
        return open.get(RANDOM.nextInt(open.size()));
    }

    /** Launches this entity's projectile from its position, if there is room for it. */
    protected void fireProjectile() {
        fireProjectile(projectile);
    }

    /** Launches that projectile from this entity's position, if there is room for it. */
    protected void fireProjectile(ProjectileUseCase thrown) {
        launcher.launch(thrown);
    }

    /** @return true if enough time has passed since its last shot */
    protected boolean isShotReady() {
        return launcher.isReady();
    }

    /** One frame less to wait for the next shot. */
    protected void tickShotCooldown() {
        launcher.tick();
    }

    /** @return where they spend the night, or empty if they just go away */
    public Optional<TileLocation> home() {
        return Optional.empty();
    }

    public void speak() {
        List<String> lines = dialogues.get();
        if (lines.isEmpty()) {
            return;
        }
        if (dialogueIndex >= lines.size()) {
            dialogueIndex = 0;
        }

        events().showDialogue(lines.get(dialogueIndex));
        dialogueIndex++;

        // Turn to face the player
        direction = game.player().direction().opposite();
    }

    public void dropItem(ItemUseCase droppedItem) {
        droppedItem.moveTo(worldX, worldY);
        game.world().addObject(game.world().currentMap(), droppedItem);
    }

    /** @return true if whoever looks for a way has to go round it: it is big and stays where it is */
    public boolean isObstacle() {
        return false;
    }

    /** @return what it carries in its arms, in sight of everyone; usually nothing */
    public Optional<ItemUseCase> carried() {
        return Optional.empty();
    }

    /** @return how much of it is already mended while it is being repaired, 0 to 1; empty the rest of the time */
    public OptionalDouble repairProgress() {
        return OptionalDouble.empty();
    }

    /**
     * Throws 4 particles from {@code target} with the look defined by {@code generator}; none if it has no look for
     * them.
     */
    public void generateParticle(EntityUseCase generator, EntityUseCase target) {
        ParticleStyle style = generator.getParticleStyle();
        if (style == null) {
            return; // A grenade hit with a sword, for example
        }
        for (Velocity velocity : PARTICLE_VELOCITIES) {
            game.world().particles.add(new ParticleUseCase(game, target, style, velocity));
        }
    }

    // ------------------------------------------------------------------
    // Collisions and combat
    // ------------------------------------------------------------------

    /** Looks at its next step: whatever is in the way blocks it, and touching somebody may hurt. */
    public void checkCollision() {
        contactUseCase.check();
    }

    /** @return the tiles it does not walk through, even if there is nothing there; never null */
    public Predicate<GridPoint> tilesItAvoids() {
        return contactUseCase.tilesItAvoids();
    }

    /** @return true if it neither goes into a refuge nor comes near it: monsters and machines */
    public boolean staysOutOfRefuges() {
        return false;
    }

    /**
     * Turns towards the next tile of the shortest path to (goalCol, goalRow).
     *
     * @return true if there is a path
     */
    public boolean searchPath(int goalCol, int goalRow) {
        return pathWalkerUseCase.turnTowards(goalCol, goalRow);
    }

    // ------------------------------------------------------------------
    // Sprites (only names; infrastructure.drivenadapters.render turns them into images)
    // ------------------------------------------------------------------

    /** @return its pictures walking or standing */
    public SpriteSetUseCase walkSprites() {
        return look.walkSprites();
    }

    /** @return true if it has pictures of attacking or aiming */
    public boolean hasAttackSprites() {
        return look.attackSprites() != null;
    }

    /** @return where the shots of what they aim with come out; by default they come from the middle of the tile */
    public Muzzle muzzle() {
        return Muzzle.NONE;
    }

    /** @return how many pixels to the right of its place it is seen; 0 for almost everything */
    public int shiftX() {
        return 0;
    }

    /** @return how many pixels below its place it is seen; 0 for almost everything */
    public int shiftY() {
        return 0;
    }

    /** @return true if its pictures are those of a grown-up, a third bigger than a tile */
    public boolean isTall() {
        return look.isTall();
    }

    /** @return the picture of this moment: walking or standing */
    public Sprite walkFrame() {
        return look.walkFrame(direction, spriteFrame == FIRST_FRAME);
    }

    /** @return how it looks standing still */
    public Sprite standingFrame() {
        return look.walkSprites().frame(direction, true);
    }

    /** @return the picture of this moment while it attacks; only if {@link #hasAttackSprites()} */
    public Sprite attackFrame() {
        return look.attackSprites().frame(direction, spriteFrame == FIRST_FRAME);
    }
}
