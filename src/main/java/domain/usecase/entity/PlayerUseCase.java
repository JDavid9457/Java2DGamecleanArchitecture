package domain.usecase.entity;

import java.util.List;
import java.util.Objects;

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
import domain.model.item.Muzzle;
import domain.model.text.GameText;
import domain.model.text.StoryText;
import domain.usecase.entity.gateway.PlayerSurroundings;
import domain.usecase.item.BootsUseCase;
import domain.usecase.item.BulletproofVestUseCase;
import domain.usecase.item.FlashlightUseCase;
import domain.usecase.item.GunUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.NormalSwordUseCase;
import domain.usecase.item.ShieldUseCase;
import domain.usecase.item.WeaponUseCase;
import domain.usecase.item.WoodShieldUseCase;
import domain.usecase.item.gateway.ItemUser;
import domain.usecase.projectile.FireballUseCase;
import domain.usecase.vehicle.gateway.Vehicle;
import domain.usecase.world.CollisionCheckerUseCase;

public class PlayerUseCase extends EntityUseCase implements ItemUser {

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

    // Enter was pressed this frame (set by PlayInputUseCase, consumed by the player and the map events)
    private boolean enterPressed;

    public final int screenX;
    public final int screenY;
    private boolean attackCanceled = false;
    private final PlayerSurroundings surroundings;
    private EquipmentUseCase equipmentUseCase;
    private final ItemPickerUseCase hands;
    private final RangedAttacksUseCase ranged;
    private final ConversationUseCase conversationUseCase;
    private Wallet wallet;
    private final PlayerCombatUseCase combat;
    private final VicesUseCase vicesUseCase;
    private final Hunger hunger = new Hunger();
    private final DrivingUseCase drivingUseCase;
    private final WorkUseCase workUseCase = new WorkUseCase();
    // They are walking in this frame; and how long they have walked, for the picture of the step
    private boolean stepping;
    private int stride;
    private final ShieldGuardUseCase guard = new ShieldGuardUseCase();
    private final PlayerGrowthUseCase growth;
    private final PlayerBelongingsUseCase belongings;
    private final MeleeAttacksUseCase melee;
    private final SwimmingUseCase swimmingUseCase;
    // A speed tonic (blue potion) at work
    private final TimedEffect haste = new TimedEffect();

    public PlayerUseCase(PlayerSurroundings game) {
        super(game);
        surroundings = game;
        type = EntityType.PLAYER;

        screenX = (game.dimensions().screenWidth() - game.dimensions().tileSize()) / 2;
        screenY = (game.dimensions().screenHeight() - game.dimensions().tileSize()) / 2;

        solidArea = SOLID_AREA;
        combat = new PlayerCombatUseCase(game, this);
        ranged = new RangedAttacksUseCase(game, this);
        conversationUseCase = new ConversationUseCase(game, this);
        vicesUseCase = new VicesUseCase(game, this);
        drivingUseCase = new DrivingUseCase(game, this);
        hands = new ItemPickerUseCase(game, this);
        growth = new PlayerGrowthUseCase(game, this);
        belongings = new PlayerBelongingsUseCase(this, hands);
        melee = new MeleeAttacksUseCase(game, this);
        swimmingUseCase = new SwimmingUseCase(game, this);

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
        equipmentUseCase = new EquipmentUseCase(new NormalSwordUseCase(events()), new WoodShieldUseCase(events()));
        projectile = new FireballUseCase(game);
        belongings.emptyPouch();
        vicesUseCase.state().clear();
        hunger.eat();
        drivingUseCase.leave();
        workUseCase.giveUp();
        haste.stop();
        guard.lower();
        attack = growth.calculateAttack();
        defense = growth.calculateDefense();
    }

    /** Where a new game starts, on the world map, wherever they were. */
    public void setDefaultPositions() {
        game.world().goToMap(GameMap.WORLD.ordinal());
        drivingUseCase.leave();
        workUseCase.giveUp();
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
        look().useAttackSprites(equipmentUseCase.weapon().attackSprites(), ATTACK_SPRITE_TILES);
    }

    @Override
    public void update() {
        speech().tick();
        vicesUseCase.update();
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
        swimmingUseCase.update();
        workUseCase.tick();
        boolean busy = surroundings.isPlayerBusy() || vicesUseCase.state().isSick() || workUseCase.isActive();
        if (attacking) {
            melee.update();
        } else if (busy) {
            standStill();
        } else if (surroundings.input().isHeld(GameAction.GUARD) && !swimmingUseCase.isActive()
                && equipmentUseCase.shield().canBeRaised()) {
            holdShield();
        } else {
            guard.lower();
            if (isMoveOrActionRequested()) {
                moveOrAct();
            }
        }

        // In the rain or in the water, hot tools cool down twice as fast
        equipmentUseCase.coolDown(inventory().items(), surroundings.isRainingHere() || swimmingUseCase.isActive() ? 2
                : 1);
        haste.tick();
        updateSpeed();
        if (!swimmingUseCase.isActive() && !busy) {
            ranged.update();
        }
    }

    private void drive() {
        boolean getOut = enterPressed;
        enterPressed = false;
        drivingUseCase.update(getOut, !vicesUseCase.state().isSick());
        haste.tick();
    }

    // The same keys as on foot; the drunk do not drive straight either
    void steer() {
        updateDirectionFromKeys();
        direction = vicesUseCase.stagger(direction);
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
        drivingUseCase.start(Objects.requireNonNull(vehicle, "vehicle"));
    }

    /** True while they drive: they are not seen, and no hand reaches them. */
    public boolean isDriving() {
        return drivingUseCase.isActive();
    }

    /**
     * Works with their hands for a while.
     *
     * @param frames how long, &gt;= 1
     * @param done   what happens at the end, not null
     */
    public void workOn(int frames, Runnable done) {
        workUseCase.start(frames, done);
    }

    /** @return what they are doing with their hands, never null */
    public WorkUseCase work() {
        return workUseCase;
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
        return inventory().items().stream().anyMatch(FlashlightUseCase.class::isInstance);
    }

    /** @return true while in the water: slow, and with no weapon, shield or throw */
    public boolean isSwimming() {
        return swimmingUseCase.isActive();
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
            direction = vicesUseCase.stagger(direction);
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
        combat.contactMonster(game.collisionChecker().checkEntity(this, game.world().monsters,
                PlayerUseCase::isInTheWay));
        game.collisionChecker().checkEntity(this, game.world().interactiveTiles);
        surroundings.checkMapEvents();
        // Near somebody, Enter is for talking, never for the weapon
        if (enterPressed && !attackCanceled) {
            attackCanceled = conversationUseCase.talkToTheNearest();
        }
    }

    // Their own robots let them pass, and their weapon does not touch them
    static boolean isInTheWay(EntityUseCase monster) {
        return !monster.isOnPlayersSide();
    }

    private void startAttackIfRequested() {
        if (enterPressed && attackCanceled) {
            ranged.holdFire();
        }
        if (swimmingUseCase.isActive()) {
            // No weapon works in the water
            enterPressed = false;
            attackCanceled = false;
            return;
        }
        if (enterPressed && !attackCanceled && !equipmentUseCase.weapon().canFight()) {
            events().showMessage(StoryText.NOTHING_TO_FIGHT_WITH.text());
        } else if (enterPressed && !attackCanceled && equipmentUseCase.weapon() instanceof GunUseCase gunUseCase) {
            ranged.shoot(gunUseCase, true);
        } else if (enterPressed && !attackCanceled && equipmentUseCase.weapon().isHot()) {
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
        if (enterPressed && index != CollisionCheckerUseCase.NO_HIT) {
            attackCanceled = true;
            game.world().npcsHere()[index].speak();
        }
    }

    /** Takes this weapon in hand: attack, reach and swing images change. */
    @Override
    public void equip(WeaponUseCase weaponUseCase) {
        equipmentUseCase.equip(weaponUseCase);
        updateSpeed();
        attack = growth.calculateAttack();
        useAttackSprites();
    }

    /** Takes this shield in hand: defense changes. */
    @Override
    public WeaponUseCase weapon() {
        return equipmentUseCase.weapon();
    }

    /** @return that of the gun in hand */
    @Override
    public Muzzle muzzle() {
        return weapon() instanceof GunUseCase gunUseCase ? gunUseCase.muzzle() : Muzzle.NONE;
    }

    @Override
    public void equip(ShieldUseCase shieldUseCase) {
        equipmentUseCase.equip(shieldUseCase);
        defense = growth.calculateDefense();
    }

    /** Puts this vest on, or takes it off. */
    @Override
    public void wear(BulletproofVestUseCase vest) {
        equipmentUseCase.wear(vest);
    }

    /** Puts these boots on, or takes them off. */
    @Override
    public void wear(BootsUseCase bootsUseCase) {
        equipmentUseCase.wear(bootsUseCase);
        events().showMessage(equipmentUseCase.boots().isPresent() ? GameText.BOOTS_ON.text() : GameText.BOOTS_OFF
                .text());
    }

    /** @return how easy they are to notice for whoever looks and listens: 1, or less with silent boots */
    public double noticeability() {
        return equipmentUseCase.boots().isPresent() ? BootsUseCase.NOTICEABILITY : 1;
    }

    /** The shield raised with Space: blocks what comes from the front. */
    public ShieldGuardUseCase guard() {
        return guard;
    }

    /** @return their experience and strength, never null */
    public PlayerGrowthUseCase growth() {
        return growth;
    }

    /** @return what they carry, never null */
    public PlayerBelongingsUseCase belongings() {
        return belongings;
    }

    /** How the player hurts things and gets hurt. */
    public PlayerCombatUseCase combat() {
        return combat;
    }

    /** The weapon and shield in hand. */
    public EquipmentUseCase equipment() {
        return equipmentUseCase;
    }

    /** @return how drunk they are, what they see and whether they are being sick, never null */
    public Intoxication intoxication() {
        return vicesUseCase.state();
    }

    @Override
    public void drinkLiquor() {
        vicesUseCase.drink();
    }

    @Override
    public void smoke() {
        vicesUseCase.smoke();
    }

    @Override
    public void hallucinate() {
        vicesUseCase.hallucinate();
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
        int load = inventory().items().stream().mapToInt(ItemUseCase::load).max().orElse(0);
        int base = swimmingUseCase.isActive() ? SWIM_SPEED : defaultSpeed - Math.max(load, equipmentUseCase.weapon()
                .slowdown());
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
    public void openWorkshop(ItemUseCase first) {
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
    public boolean isEquipped(ItemUseCase itemUseCase) {
        return equipmentUseCase.isEquipped(itemUseCase);
    }

}