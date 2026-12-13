package domain.usecase.entity;

import java.util.List;
import java.util.Random;

import domain.model.character.Gauge;
import domain.model.character.Inventory;
import domain.model.game.Sprite;
import domain.model.gateways.GameEvents;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.model.geometry.Velocity;
import domain.model.pathfinding.GridPoint;
import domain.usecase.GameContext;
import domain.usecase.item.Item;

/**
 * Base class of everything that lives in the world: player, NPCs, monsters,
 * items, projectiles, particles and interactive tiles.
 *
 * It holds the data and the behavior (moving, colliding, animating).
 * It does NOT draw itself: drawing lives in infrastructure.drivenadapters.render.
 */
public class Entity {

    protected static final Random RANDOM = new Random();

    // An NPC or monster picks a new random direction every 2 seconds
    private static final int WANDER_INTERVAL_FRAMES = 120;
    private static final int WALK_ANIMATION_FRAMES = 26;
    private static final int INVINCIBLE_FRAMES = 40;
    private static final int KNOCK_BACK_FRAMES = 10;
    // Each blink of the dying animation lasts 5 frames; 8 blinks in total
    public static final int DYING_BLINK_FRAMES = 5;
    private static final int DYING_TOTAL_FRAMES = DYING_BLINK_FRAMES * 8;
    // A monster's health bar stays visible for 10 seconds after being hit
    private static final int HP_BAR_VISIBLE_FRAMES = 600;
    public static final int SHOT_COOLDOWN_FRAMES = 30;

    // The four particles thrown when something breaks or is hit
    private static final Velocity[] PARTICLE_VELOCITIES = {
            new Velocity(-2, -1), new Velocity(2, -1), new Velocity(-2, 1), new Velocity(2, 1) };

    // Walking animation: every character alternates between two frames
    public static final int FIRST_FRAME = 1;
    public static final int SECOND_FRAME = 2;
    // Solid area of an entity that does not define its own: the whole tile
    private static final int DEFAULT_SOLID_SIZE = 48;
    // File name endings of the walking frames: name_up_1, name_up_2 ... name_right_2
    protected static final String UP_1 = "_up_1";
    protected static final String UP_2 = "_up_2";
    protected static final String DOWN_1 = "_down_1";
    protected static final String DOWN_2 = "_down_2";
    protected static final String LEFT_1 = "_left_1";
    protected static final String LEFT_2 = "_left_2";
    protected static final String RIGHT_1 = "_right_1";
    protected static final String RIGHT_2 = "_right_2";

    protected GameContext game;

    public Sprite up1, up2, down1, down2, left1, left2, right1, right2;
    public Sprite attackUp1, attackUp2, attackDown1, attackDown2, attackLeft1, attackLeft2, attackRight1,
            attackRight2;
    public Sprite image, image2, image3;
    // Part of the sprite that collides, relative to (worldX, worldY)
    public Box solidArea = new Box(0, 0, DEFAULT_SOLID_SIZE, DEFAULT_SOLID_SIZE);
    // Reach of a weapon in front of whoever holds it
    public Box attackArea = Box.EMPTY;
    public boolean collision = false;
    List<String> dialogues = List.of();

    // STATE
    public int worldX, worldY;
    public Direction direction = Direction.DOWN;
    public int spriteFrame = FIRST_FRAME;
    int dialogueIndex = 0;
    public boolean collisionOn = false;
    public boolean invincible = false;
    public boolean attacking = false;
    // Set by setAction() to stay where it is this frame (for example, to aim)
    protected boolean standStill;
    public boolean alive = true;
    public boolean dying = false;
    public boolean healthBarVisible = false;
    protected boolean onPath = false;
    public boolean knockBack = false;

    // COUNTER
    protected int spriteCounter = 0;
    protected int actionLockCounter = 0;
    protected int invincibleCounter = 0;
    protected int shotAvailableCounter = 0;
    protected int dyingCounter = 0;
    int healthBarCounter = 0;
    int knockBackCounter = 0;
    // Knocked out (parry, stone) or dizzy (bottle) for a while
    private final Daze daze = new Daze();
    private final Speech speech = new Speech();

    // CHARACTER ATTRIBUTES
    protected String name;
    protected int defaultSpeed;
    public int speed;
    private final Gauge life = new Gauge(0);
    private final Gauge mana = new Gauge(0);
    protected int level;
    protected int strength;
    protected int dexterity;
    protected int attack;
    protected int defense;
    protected int exp;
    protected int nextLevelExp;
    public Projectile projectile;

    // ITEM ATTRIBUTES
    public static final int MAX_INVENTORY_SIZE = 20;
    private final Inventory<Item> inventory = new Inventory<>(MAX_INVENTORY_SIZE);
    protected int useCost;
    public int knockBackPower = 0;

    // TYPE
    public EntityType type;

    public Entity(GameContext game) {
        this.game = game;
    }

    /** Life points; for an interactive tile, the hits it can still take. */
    /** @return the name shown in messages ("Green Slime"); null for things without one */
    public String name() {
        return name;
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

    public Gauge life() {
        return life;
    }

    /** Mana points, spent on spells. */
    public Gauge mana() {
        return mana;
    }

    /** What it carries (for a merchant, what it sells). */
    public Inventory<Item> inventory() {
        return inventory;
    }

    /** True if the item is in hand; only the player equips items. */
    public boolean isEquipped(Item item) {
        return false;
    }

    /** Where to report what happens (messages, dialogues, sounds); see {@link GameEvents}. */
    protected GameEvents events() {
        return game.events;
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

    /** @return what it says out loud, shown in a bubble over its head; never null */
    public Speech speech() {
        return speech;
    }

    /**
     * @return true if it stays out in the open at night; the others are gone
     *         from the world map while it is dark. Only zombies do
     */
    public boolean comesOutAtNight() {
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
     * @param player the player that was hurt, not null
     */
    public void landedHitOn(Player player) {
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
        speech.tick();
        if (knockBack) {
            updateKnockBack();
        } else if (daze.isDazed()) {
            // Knocked out or dizzy, it stays where it is, without even moving its legs
            daze.tick();
        } else {
            setAction();
            checkCollision();
            if (!collisionOn && !standStill) {
                moveForward(direction);
            }
            standStill = false;
        }

        if (!daze.isDazed()) {
            animateWalk(WALK_ANIMATION_FRAMES);
        }
        updateInvincibility(INVINCIBLE_FRAMES);
        updateHealthBar();
        tickShotCooldown();
    }

    // Pushed in the direction the player is facing until it hits something
    private void updateKnockBack() {
        checkCollision();
        if (collisionOn) {
            stopKnockBack();
            return;
        }

        moveForward(game.player().direction);
        knockBackCounter++;
        if (knockBackCounter == KNOCK_BACK_FRAMES) {
            stopKnockBack();
        }
    }

    private void stopKnockBack() {
        knockBackCounter = 0;
        knockBack = false;
        speed = defaultSpeed;
    }

    /**
     * Knocks it out: it does not move, attack or throw anything for a while
     * (after being pushed back, if it was).
     *
     * @param frames how long, &gt;= 0
     * @throws IllegalArgumentException if frames is negative
     */
    public void stun(int frames) {
        daze.knockOut(frames);
    }

    /**
     * Makes it dizzy: like a stone's knock out, it stands still and does not
     * attack or throw anything for a while; only its look is different.
     *
     * @param frames how long, &gt;= 0
     * @throws IllegalArgumentException if frames is negative
     */
    public void makeDizzy(int frames) {
        daze.makeDizzy(frames);
    }

    /** @return true while knocked out (parry, stone) */
    public boolean isStunned() {
        return daze.kind() == Daze.Kind.KNOCKED_OUT;
    }

    /** @return true while knocked out or dizzy: it cannot attack */
    public boolean isDazed() {
        return daze.isDazed();
    }

    /** @return how it is dazed now, for drawing stars or a spiral over its head */
    public Daze.Kind dazeKind() {
        return daze.kind();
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

    /** After being hit, the entity cannot be hurt again for {@code frames} frames. */
    protected void updateInvincibility(int frames) {
        if (!invincible) {
            return;
        }
        invincibleCounter++;
        if (invincibleCounter > frames) {
            invincible = false;
            invincibleCounter = 0;
        }
    }

    private void updateHealthBar() {
        if (invincible) {
            healthBarVisible = true;
            healthBarCounter = 0;
        } else if (healthBarVisible) {
            healthBarCounter++;
            if (healthBarCounter > HP_BAR_VISIBLE_FRAMES) {
                healthBarCounter = 0;
                healthBarVisible = false;
            }
        }
    }

    protected void tickShotCooldown() {
        if (shotAvailableCounter < SHOT_COOLDOWN_FRAMES) {
            shotAvailableCounter++;
        }
    }

    // ------------------------------------------------------------------
    // Behaviors shared by NPCs and monsters
    // ------------------------------------------------------------------

    /** Walks in a random direction, changing it every 2 seconds. */
    protected void wanderRandomly() {
        actionLockCounter++;
        if (actionLockCounter == WANDER_INTERVAL_FRAMES) {
            direction = Direction.random(RANDOM);
            actionLockCounter = 0;
        }
    }

    /** Launches this entity's projectile from its position, if there is room for it. */
    protected void fireProjectile() {
        fireProjectile(projectile);
    }

    /** Launches that projectile from this entity's position, if there is room for it. */
    protected void fireProjectile(Projectile thrown) {
        thrown.launchFrom(this);

        Entity[] projectiles = game.world.projectilesHere();
        for (int i = 0; i < projectiles.length; i++) {
            if (projectiles[i] == null) {
                projectiles[i] = thrown;
                break;
            }
        }
        shotAvailableCounter = 0;
    }

    public void speak() {
        if (dialogues.isEmpty()) {
            return;
        }
        if (dialogueIndex >= dialogues.size()) {
            dialogueIndex = 0;
        }

        events().showDialogue(dialogues.get(dialogueIndex));
        dialogueIndex++;

        // Turn to face the player
        direction = game.player().direction.opposite();
    }

    public void dropItem(Item droppedItem) {
        Item[] objects = game.world.objectsHere();
        for (int i = 0; i < objects.length; i++) {
            if (objects[i] == null) {
                objects[i] = droppedItem;
                droppedItem.worldX = worldX;
                droppedItem.worldY = worldY;
                break;
            }
        }
    }

    /** Throws 4 particles from {@code target} with the look defined by {@code generator}. */
    public void generateParticle(Entity generator, Entity target) {
        ParticleStyle style = generator.getParticleStyle();
        for (Velocity velocity : PARTICLE_VELOCITIES) {
            game.world.particles.add(new Particle(game, target, style, velocity));
        }
    }

    // ------------------------------------------------------------------
    // Collisions and combat
    // ------------------------------------------------------------------

    public void checkCollision() {
        collisionOn = false;
        game.collisionChecker.checkTile(this);
        game.collisionChecker.checkObject(this, false);
        game.collisionChecker.checkEntity(this, game.world.npcs);
        game.collisionChecker.checkEntity(this, game.world.monsters);
        game.collisionChecker.checkEntity(this, game.world.interactiveTiles);
        boolean contactPlayer = game.collisionChecker.checkPlayer(this);

        if (this.type == EntityType.MONSTER && contactPlayer) {
            game.player().combat().takeHit(this);
        }
    }

    // ------------------------------------------------------------------
    // Path finding (used by NPCs that follow the player)
    // ------------------------------------------------------------------

    /** Turns towards the next tile of the shortest path to (goalCol, goalRow). */
    public void searchPath(int goalCol, int goalRow) {
        int startCol = (worldX + solidArea.x()) / game.dimensions.tileSize();
        int startRow = (worldY + solidArea.y()) / game.dimensions.tileSize();

        List<GridPoint> path = game.pathFinder.findPath(new GridPoint(startCol, startRow), new GridPoint(goalCol, goalRow));

        if (!path.isEmpty()) {
            GridPoint next = path.get(0);
            turnTowards(next.col() * game.dimensions.tileSize(), next.row() * game.dimensions.tileSize());
        }
    }

    // Chooses the direction that moves this entity's solid area into the tile at (nextX, nextY)
    private void turnTowards(int nextX, int nextY) {
        Box box = solidBoxInWorld();
        int left = box.x();
        int right = box.right();
        int top = box.y();
        int bottom = box.bottom();
        boolean insideColumn = left >= nextX && right < nextX + game.dimensions.tileSize();
        boolean insideRow = top >= nextY && bottom < nextY + game.dimensions.tileSize();

        if (insideColumn && top != nextY) {
            direction = top > nextY ? Direction.UP : Direction.DOWN;
        } else if (insideRow) {
            turnHorizontally(left, nextX);
        } else if (top != nextY && left != nextX) {
            turnDiagonally(top > nextY, left > nextX);
        }
    }

    private void turnHorizontally(int left, int nextX) {
        if (left > nextX) {
            direction = Direction.LEFT;
        } else if (left < nextX) {
            direction = Direction.RIGHT;
        }
    }

    // The next tile is diagonal: try the vertical move first, else go sideways
    private void turnDiagonally(boolean goalIsAbove, boolean goalIsLeft) {
        direction = goalIsAbove ? Direction.UP : Direction.DOWN;
        checkCollision();
        if (collisionOn) {
            direction = goalIsLeft ? Direction.LEFT : Direction.RIGHT;
        }
    }

    /** The solid area in world coordinates. */
    public Box solidBoxInWorld() {
        return solidArea.movedBy(worldX, worldY);
    }

    // ------------------------------------------------------------------
    // Sprites (only names; infrastructure.drivenadapters.render turns them into images)
    // ------------------------------------------------------------------

    /** The eight walking frames name_up_1, name_up_2 ... name_right_2, one tile each. */
    protected void useWalkSprites(String name) {
        up1 = Sprite.tile(name + UP_1);
        up2 = Sprite.tile(name + UP_2);
        down1 = Sprite.tile(name + DOWN_1);
        down2 = Sprite.tile(name + DOWN_2);
        left1 = Sprite.tile(name + LEFT_1);
        left2 = Sprite.tile(name + LEFT_2);
        right1 = Sprite.tile(name + RIGHT_1);
        right2 = Sprite.tile(name + RIGHT_2);
    }

    /** For characters that only have front images: name_down_1 / name_down_2 in every direction. */
    protected void useFrontSprites(String name) {
        useFramesForAllDirections(Sprite.tile(name + DOWN_1), Sprite.tile(name + DOWN_2));
    }

    /** Uses the same two walking frames whatever the direction. */
    protected void useFramesForAllDirections(Sprite first, Sprite second) {
        up1 = first;
        down1 = first;
        left1 = first;
        right1 = first;
        up2 = second;
        down2 = second;
        left2 = second;
        right2 = second;
    }
}
