package domain.usecase.entity;

import java.util.List;
import java.util.Objects;

import domain.contracts.ItemUser;
import domain.contracts.PlayerSurroundings;
import domain.contracts.Vehicle;
import domain.model.character.Hunger;
import domain.model.character.Intoxication;
import domain.model.character.Pouch;
import domain.model.character.TimedEffect;
import domain.model.character.Wallet;
import domain.model.entity.EntityType;
import domain.model.game.GameAction;
import domain.model.game.GameMap;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.model.text.GameText;
import domain.model.text.StoryText;
import domain.usecase.item.Boots;
import domain.usecase.item.BulletproofVest;
import domain.usecase.item.Flashlight;
import domain.usecase.item.Gun;
import domain.usecase.item.Item;
import domain.usecase.item.NormalSword;
import domain.usecase.item.Shield;
import domain.usecase.item.Weapon;
import domain.usecase.item.WoodShield;
import domain.usecase.projectile.Fireball;
import domain.usecase.world.CollisionChecker;

public class Player extends Entity implements ItemUser {

    private static final String WALK_SPRITES = "player/boy";
    // Pictures of a whole cycle of steps, and frames each one is seen
    private static final int STEPS = 8;
    private static final int STEP_FRAMES = 4;
    private static final int INVINCIBLE_FRAMES = 60;

    // Where a new game starts (world map tile)
    private static final int START_COL = 49;
    private static final int START_ROW = 55;
    private static final int SPEED = 4;
    // Swimming is slow, whatever is carried
    private static final int SWIM_SPEED = 2;
    private static final int START_MAX_LIFE = 6;
    private static final int START_MAX_MANA = 4;
    private static final int START_NEXT_LEVEL_EXP = 5;
    private static final int START_COINS = 150;
    // A speed tonic doubles the walking speed
    private static final int HASTE_BONUS = 4;
    // Whoever starves drags their feet
    private static final int STARVING_SLOWDOWN = 1;
    static final Box SOLID_AREA = new Box(12, 16, 24, 30);
    // Attack sprites are two tiles long in the direction of the swing
    private static final int ATTACK_SPRITE_TILES = 2;

    // Enter was pressed this frame (set by PlayInput, consumed by the player and the map events)
    private boolean enterPressed;

    public final int screenX;
    public final int screenY;
    private boolean attackCanceled = false;
    private final PlayerSurroundings surroundings;
    private Equipment equipment;
    private final ItemPicker hands;
    private final RangedAttacks ranged;
    private final Conversation conversation;
    private Wallet wallet;
    private final PlayerCombat combat;
    private final Vices vices;
    private final Hunger hunger = new Hunger();
    private final Driving driving;
    private final Work work = new Work();
    // They are walking in this frame; and how long they have walked, for the picture of the step
    private boolean stepping;
    private int stride;
    private final ShieldGuard guard = new ShieldGuard();
    private final PlayerGrowth growth;
    private final PlayerBelongings belongings;
    private final MeleeAttacks melee;
    private final Swimming swimming;
    // A speed tonic (blue potion) at work
    private final TimedEffect haste = new TimedEffect();

    public Player(PlayerSurroundings game) {
        super(game);
        surroundings = game;
        type = EntityType.PLAYER;

        screenX = (game.dimensions().screenWidth() - game.dimensions().tileSize()) / 2;
        screenY = (game.dimensions().screenHeight() - game.dimensions().tileSize()) / 2;

        solidArea = SOLID_AREA;
        combat = new PlayerCombat(game, this);
        ranged = new RangedAttacks(game, this);
        conversation = new Conversation(game, this);
        vices = new Vices(game, this);
        driving = new Driving(game, this);
        hands = new ItemPicker(game, this);
        growth = new PlayerGrowth(game, this);
        belongings = new PlayerBelongings(this, hands);
        melee = new MeleeAttacks(game, this);
        swimming = new Swimming(game, this);

        setDefaultValues();
        look().useFigureSprites(WALK_SPRITES, STEPS);
        useAttackSprites();
        belongings.setItems();
    }

    public void setDefaultValues() {
        worldX = game.dimensions().tileSize() * START_COL;
        worldY = game.dimensions().tileSize() * START_ROW;
        game.world().goToMap(0);
        defaultSpeed = SPEED;
        speed = defaultSpeed;
        direction = Direction.DOWN;

        // PLAYER STATUS
        level = 1;
        life().resetTo(START_MAX_LIFE);
        mana().resetTo(START_MAX_MANA);
        strength = 1;
        dexterity = 1;
        exp = 0;
        nextLevelExp = START_NEXT_LEVEL_EXP;
        wallet = new Wallet(START_COINS);
        equipment = new Equipment(new NormalSword(events()), new WoodShield(events()));
        projectile = new Fireball(game);
        belongings.emptyPouch();
        vices.state().clear();
        hunger.eat();
        driving.leave();
        work.giveUp();
        haste.stop();
        guard.lower();
        attack = growth.calculateAttack();
        defense = growth.calculateDefense();
    }

    /** Where a new game starts, on the world map, wherever they were. */
    public void setDefaultPositions() {
        game.world().goToMap(GameMap.WORLD.ordinal());
        driving.leave();
        work.giveUp();
        worldX = game.dimensions().tileSize() * START_COL;
        worldY = game.dimensions().tileSize() * START_ROW;
        direction = Direction.DOWN;
    }

    public void restoreLifeAndMana() {
        life().refill();
        mana().refill();
        hunger.eat();
        endInvincibility();
    }

    /** Swing frames of the weapon in hand. */
    public void useAttackSprites() {
        look().useAttackSprites(equipment.weapon().attackSprites(), ATTACK_SPRITE_TILES);
    }

    @Override
    public void update() {
        speech().tick();
        vices.update();
        if (isDriving()) {
            drive();
        } else {
            walkAndAct();
        }
        recovery().tick(INVINCIBLE_FRAMES);
        tickShotCooldown();
        checkGameOver();
    }

    // One frame on foot (or swimming)
    private void walkAndAct() {
        stepping = false;
        swimming.update();
        work.tick();
        boolean busy = surroundings.isPlayerBusy() || vices.state().isSick() || work.isActive();
        if (attacking) {
            melee.update();
        } else if (busy) {
            standStill();
        } else if (surroundings.input().isHeld(GameAction.GUARD) && !swimming.isActive() && equipment.shield().canBeRaised()) {
            holdShield();
        } else {
            guard.lower();
            if (isMoveOrActionRequested()) {
                moveOrAct();
            }
        }

        // In the rain or in the water, hot tools cool down twice as fast
        equipment.coolDown(inventory().items(), surroundings.isRainingHere() || swimming.isActive() ? 2 : 1);
        haste.tick();
        updateSpeed();
        if (!swimming.isActive() && !busy) {
            ranged.update();
        }
    }

    private void drive() {
        boolean getOut = enterPressed;
        enterPressed = false;
        driving.update(getOut, !vices.state().isSick());
        haste.tick();
    }

    // The same keys as on foot; the drunk do not drive straight either
    void steer() {
        updateDirectionFromKeys();
        direction = vices.stagger(direction);
    }

    // What of them collides: their body, or the vehicle they are in
    void takeUp(Box area) {
        solidArea = area;
    }

    void touchThings() {
        hands.touch(game.collisionChecker().checkObject(this, true));
    }

    /**
     * Gets into a vehicle; Enter gets out again.
     *
     * @param vehicle not null
     */
    public void getInto(Vehicle vehicle) {
        attackCanceled = true;
        driving.start(Objects.requireNonNull(vehicle, "vehicle"));
    }

    /** True while they drive: they are not seen, and no hand reaches them. */
    public boolean isDriving() {
        return driving.isActive();
    }

    /**
     * Works with their hands for a while.
     *
     * @param frames how long, &gt;= 1
     * @param done   what happens at the end, not null
     */
    public void workOn(int frames, Runnable done) {
        work.start(frames, done);
    }

    /** @return what they are doing with their hands, never null */
    public Work work() {
        return work;
    }

    /** Enter was pressed: this frame the player talks, uses what is in front or attacks. */
    public void pressEnter() {
        enterPressed = true;
    }

    /** @return true if Enter was pressed this frame */
    public boolean isEnterPressed() {
        return enterPressed;
    }

    /** Enter has already been used for something else this frame: the weapon is not swung. */
    public void cancelAttack() {
        attackCanceled = true;
    }

    @Override
    public boolean isOnPlayersSide() {
        return true;
    }

    @Override
    public boolean canSwim() {
        return !isDriving();
    }

    /** @return true if a flashlight is carried: it lights itself in the dark */
    public boolean hasFlashlight() {
        return inventory().items().stream().anyMatch(Flashlight.class::isInstance);
    }

    /** @return true while in the water: slow, and with no weapon, shield or throw */
    public boolean isSwimming() {
        return swimming.isActive();
    }

    private boolean isMoveOrActionRequested() {
        return surroundings.input().isHeld(GameAction.UP) || surroundings.input().isHeld(GameAction.DOWN)
                || surroundings.input().isHeld(GameAction.LEFT) || surroundings.input().isHeld(GameAction.RIGHT)
                || enterPressed;
    }

    // Walk with W/A/S/D; Enter talks, attacks or interacts instead of walking
    private void moveOrAct() {
        updateDirectionFromKeys();
        if (!enterPressed) {
            direction = vices.stagger(direction);
        }
        checkCollisionsAndInteractions();

        if (!collisionOn && !enterPressed) {
            moveForward(direction);
        }

        startAttackIfRequested();
        stepping = true;
        stride = (stride + 1) % (STEPS * STEP_FRAMES);
    }

    /** @return the picture of this step, or standing still if they are not walking */
    @Override
    public Sprite walkFrame() {
        return stepping ? walkSprites().step(direction, stride / STEP_FRAMES) : standingFrame();
    }

    // Space held: the shield stays up and the player stands still, but can turn to face a monster
    private void holdShield() {
        guard.hold();
        updateDirectionFromKeys();
        enterPressed = false;
    }

    // With the phone in both hands
    private void standStill() {
        guard.lower();
        enterPressed = false;
    }

    private void updateDirectionFromKeys() {
        if (surroundings.input().isHeld(GameAction.UP)) {
            direction = Direction.UP;
        } else if (surroundings.input().isHeld(GameAction.DOWN)) {
            direction = Direction.DOWN;
        } else if (surroundings.input().isHeld(GameAction.LEFT)) {
            direction = Direction.LEFT;
        } else if (surroundings.input().isHeld(GameAction.RIGHT)) {
            direction = Direction.RIGHT;
        }
    }

    private void checkCollisionsAndInteractions() {
        collisionOn = false;
        game.collisionChecker().checkTile(this);
        hands.touch(game.collisionChecker().checkObject(this, true));
        interactWithNpc(game.collisionChecker().checkEntity(this, game.world().npcs));
        combat.contactMonster(game.collisionChecker().checkEntity(this, game.world().monsters, Player::isInTheWay));
        game.collisionChecker().checkEntity(this, game.world().interactiveTiles);
        surroundings.checkMapEvents();
        // Near somebody, Enter is for talking, never for the weapon
        if (enterPressed && !attackCanceled) {
            attackCanceled = conversation.talkToTheNearest();
        }
    }

    // Their own robots let them pass, and their weapon does not touch them
    static boolean isInTheWay(Entity monster) {
        return !monster.isOnPlayersSide();
    }

    private void startAttackIfRequested() {
        if (enterPressed && attackCanceled) {
            ranged.holdFire();
        }
        if (swimming.isActive()) {
            // No weapon works in the water
            enterPressed = false;
            attackCanceled = false;
            return;
        }
        if (enterPressed && !attackCanceled && !equipment.weapon().canFight()) {
            events().showMessage(StoryText.NOTHING_TO_FIGHT_WITH.text());
        } else if (enterPressed && !attackCanceled && equipment.weapon() instanceof Gun gun) {
            ranged.shoot(gun, true);
        } else if (enterPressed && !attackCanceled && equipment.weapon().isHot()) {
            events().showMessage(GameText.CHAINSAW_HOT.text());
        } else if (enterPressed && !attackCanceled) {
            melee.start();
        }
        attackCanceled = false;
        enterPressed = false;
    }

    /** The kick of a gun that has just been fired, shown for a moment. */
    void recoil() {
        attacking = true;
        spriteCounter = 0;
    }

    private void checkGameOver() {
        if (life().isEmpty()) {
            events().gameOver();
        }
    }

    public void interactWithNpc(int index) {
        if (enterPressed && index != CollisionChecker.NO_HIT) {
            attackCanceled = true;
            game.world().npcsHere()[index].speak();
        }
    }

    /** Takes this weapon in hand: attack, reach and swing images change. */
    @Override
    public void equip(Weapon weapon) {
        equipment.equip(weapon);
        updateSpeed();
        attack = growth.calculateAttack();
        useAttackSprites();
    }

    /** Takes this shield in hand: defense changes. */
    @Override
    public Weapon weapon() {
        return equipment.weapon();
    }

    @Override
    public void equip(Shield shield) {
        equipment.equip(shield);
        defense = growth.calculateDefense();
    }

    /** Puts this vest on, or takes it off. */
    @Override
    public void wear(BulletproofVest vest) {
        equipment.wear(vest);
    }

    /** Puts these boots on, or takes them off. */
    @Override
    public void wear(Boots boots) {
        equipment.wear(boots);
        events().showMessage(equipment.boots().isPresent() ? GameText.BOOTS_ON.text() : GameText.BOOTS_OFF.text());
    }

    /** @return how easy they are to notice for whoever looks and listens: 1, or less with silent boots */
    public double noticeability() {
        return equipment.boots().isPresent() ? Boots.NOTICEABILITY : 1;
    }

    /** The shield raised with Space: blocks what comes from the front. */
    public ShieldGuard guard() {
        return guard;
    }

    /** @return their experience and strength, never null */
    public PlayerGrowth growth() {
        return growth;
    }

    /** @return what they carry, never null */
    public PlayerBelongings belongings() {
        return belongings;
    }

    /** How the player hurts things and gets hurt. */
    public PlayerCombat combat() {
        return combat;
    }

    /** The weapon and shield in hand. */
    public Equipment equipment() {
        return equipment;
    }

    /** @return how drunk they are, what they see and whether they are being sick, never null */
    public Intoxication intoxication() {
        return vices.state();
    }

    @Override
    public void drinkLiquor() {
        vices.drink();
    }

    @Override
    public void smoke() {
        vices.smoke();
    }

    @Override
    public void hallucinate() {
        vices.hallucinate();
    }

    @Override
    public void hasten(int frames) {
        haste.start(frames);
        updateSpeed();
    }

    /** @return how long they have been waiting for their meal, never null */
    public Hunger hunger() {
        return hunger;
    }

    @Override
    public boolean isHungry() {
        return hunger.isHungry();
    }

    @Override
    public void eat() {
        hunger.eat();
    }

    /** @return the speed tonic: whether it is at work and how much of it is left */
    public TimedEffect haste() {
        return haste;
    }

    // Heavy weapons slow the player down; a speed tonic makes them faster
    private void updateSpeed() {
        int load = inventory().items().stream().mapToInt(Item::load).max().orElse(0);
        int base = swimming.isActive() ? SWIM_SPEED : defaultSpeed - Math.max(load, equipment.weapon().slowdown());
        speed = base + (haste.isActive() ? HASTE_BONUS : 0) - (hunger.isStarving() ? STARVING_SLOWDOWN : 0);
    }

    /** @return the stones, bottles and bullets carried */
    @Override
    public Pouch pouch() {
        return belongings.pouch();
    }

    @Override
    public void sayOneOf(List<String> lines) {
        speech().say(GameText.pick(lines, RANDOM));
    }

    @Override
    public void openWorkshop() {
        openWorkshop(weapon());
    }

    /**
     * Opens the workshop to improve the weapons carried.
     *
     * @param first the one to begin with, if it is a weapon; not null
     */
    public void openWorkshop(Item first) {
        surroundings.openWorkshop(first);
    }

    @Override
    public void chooseSaveSlot() {
        surroundings.openSaveSlots();
    }

    /** The coins the player carries. */
    @Override
    public Wallet wallet() {
        return wallet;
    }

    /**
     * Replaces the coins carried (used when loading a saved game).
     *
     * @param coins &gt;= 0
     * @throws IllegalArgumentException if coins is negative
     */
    public void setCoins(int coins) {
        wallet = new Wallet(coins);
    }

    @Override
    public boolean isEquipped(Item item) {
        return equipment.isEquipped(item);
    }

}