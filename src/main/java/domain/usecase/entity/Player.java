package domain.usecase.entity;

import java.util.List;
import java.util.Objects;

import domain.model.character.CharacterProgress;
import domain.model.character.CoreStats;
import domain.model.character.Experience;
import domain.model.character.Hunger;
import domain.model.character.Intoxication;
import domain.model.character.Magazine;
import domain.model.character.Pouch;
import domain.model.character.TimedEffect;
import domain.model.character.Wallet;
import domain.model.exceptions.BusinessException;
import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.GameMap;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.usecase.item.BareHands;
import domain.usecase.item.Boots;
import domain.usecase.item.BulletproofVest;
import domain.usecase.item.Flashlight;
import domain.usecase.item.Gun;
import domain.usecase.item.Item;
import domain.usecase.item.ItemBag;
import domain.usecase.item.ItemCatalog;
import domain.usecase.item.ItemUser;
import domain.usecase.item.Key;
import domain.usecase.item.NoShield;
import domain.usecase.item.NormalSword;
import domain.usecase.item.Shield;
import domain.usecase.item.SwingTiming;
import domain.usecase.item.Weapon;
import domain.usecase.item.WoodShield;
import domain.usecase.projectile.Fireball;
import domain.usecase.text.GameText;
import domain.usecase.text.StoryText;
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
    // Where the swimmer is seen, inside the player's tile. It fits in one: along any row of water the player swims
    private static final Box SWIMMER_AREA = new Box(6, 16, 36, 30);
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
    // Reach of the weapon in hand, in front of the player
    private Box attackArea = Box.EMPTY;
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
    // Each swing of the weapon gets a new number: a tree takes one hit per swing
    private int swings;
    // Stones (G), bottles (B) and bullets carried
    private final Pouch pouch = new Pouch();
    private final Magazine magazine = new Magazine();
    // A speed tonic (blue potion) at work
    private boolean swimming;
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

        setDefaultValues();
        useFigureSprites(WALK_SPRITES, STEPS);
        useAttackSprites();
        setItems();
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
        pouch.clear();
        magazine.clear();
        vices.state().clear();
        hunger.eat();
        driving.leave();
        work.giveUp();
        haste.stop();
        guard.lower();
        attack = calculateAttack();
        defense = calculateDefense();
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
        invincible = false;
    }

    public void setItems() {
        inventory().clear();
        inventory().add(equipment.weapon());
        inventory().add(equipment.shield());
        inventory().add(new Key(events()));
    }

    /** Whoever survives a crash wakes up with nothing: no weapon, no shield, no money, nothing in the bag. */
    public void loseEverything() {
        inventory().clear();
        pouch.clear();
        setCoins(0);
        disarm();
    }

    /** Nothing in the hands: neither a weapon nor a shield. */
    public void disarm() {
        equip(new BareHands(events()));
        equip(new NoShield(events()));
    }

    public int calculateAttack() {
        attackArea = equipment.weapon().attackArea();

        return attack = surroundings.combatRules().attackPower(strength, equipment.weapon().attackValue());
    }

    public int calculateDefense() {
        return defense = surroundings.combatRules().defensePower(dexterity, equipment.shield().defenseValue());
    }

    /** Swing frames of the weapon in hand. */
    public void useAttackSprites() {
        useAttackSprites(equipment.weapon().attackSprites(), ATTACK_SPRITE_TILES);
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
        updateInvincibility(INVINCIBLE_FRAMES);
        tickShotCooldown();
        checkGameOver();
    }

    // One frame on foot (or swimming)
    private void walkAndAct() {
        stepping = false;
        updateSwimming();
        work.tick();
        boolean busy = surroundings.isPlayerBusy() || vices.state().isSick() || work.isActive();
        if (attacking) {
            updateAttack();
        } else if (busy) {
            standStill();
        } else if (surroundings.input().isHeld(GameAction.GUARD) && !swimming && equipment.shield().canBeRaised()) {
            holdShield();
        } else {
            guard.lower();
            if (isMoveOrActionRequested()) {
                moveOrAct();
            }
        }

        // In the rain or in the water, hot tools cool down twice as fast
        equipment.coolDown(inventory().items(), surroundings.isRainingHere() || swimming ? 2 : 1);
        haste.tick();
        updateSpeed();
        if (!swimming && !busy) {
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
        return swimming;
    }

    // In the water only when all that is seen of the swimmer is clear of the shore; jumping in splashes
    private void updateSwimming() {
        Box swimmer = SWIMMER_AREA.movedBy(worldX, worldY);
        boolean inWater = isWaterAt(swimmer.x(), swimmer.y()) && isWaterAt(swimmer.right(), swimmer.y())
                && isWaterAt(swimmer.x(), swimmer.bottom()) && isWaterAt(swimmer.right(), swimmer.bottom());
        if (inWater && !swimming) {
            events().playSound(SoundId.SPLASH);
            events().showMessage(GameText.SWIMMING.text());
            guard.lower();
        }
        swimming = inWater;
    }

    private boolean isWaterAt(int x, int y) {
        int tile = game.dimensions().tileSize();
        return game.tileMap().isWater(game.world().currentMap(), x / tile, y / tile);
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
    private static boolean isInTheWay(Entity monster) {
        return !monster.isOnPlayersSide();
    }

    private void startAttackIfRequested() {
        if (enterPressed && attackCanceled) {
            ranged.holdFire();
        }
        if (swimming) {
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
            events().playSound(SoundId.SWING_WEAPON);
            attacking = true;
            swings++;
            spriteCounter = 0;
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

    /**
     * One swing of the weapon: it winds up, then hits everything in front of
     * the player until the swing ends. Heavy weapons take longer (see
     * {@link Weapon#currentTiming()}).
     */
    public void updateAttack() {
        spriteCounter++;
        SwingTiming timing = equipment.weapon().currentTiming();

        if (spriteCounter <= timing.windUpFrames()) {
            spriteFrame = FIRST_FRAME;
        } else if (spriteCounter <= timing.endFrame()) {
            spriteFrame = SECOND_FRAME;
            if (equipment.weapon().hitsUpClose()) {
                hitWithWeapon();
            }
        } else {
            spriteFrame = FIRST_FRAME;
            spriteCounter = 0;
            attacking = false;
        }
    }

    // Temporarily moves the player's solid area to where the weapon is and checks what it touches
    private void hitWithWeapon() {
        // From where the player stands, not from where the weapon reaches
        Impact impact = Impact.of(this, equipment.weapon().edge());
        int originalX = worldX;
        int originalY = worldY;
        Box originalArea = solidArea;

        worldX += direction.dx() * attackArea.width();
        worldY += direction.dy() * attackArea.height();
        solidArea = solidArea.resized(attackArea.width(), attackArea.height());

        combat.damageMonster(game.collisionChecker().checkEntity(this, game.world().monsters, Player::isInTheWay),
                new PlayerCombat.Hit(attack, equipment.weapon().knockBackPower(), impact));
        combat.damageInteractiveTile(game.collisionChecker().checkEntity(this, game.world().interactiveTiles));
        combat.damageProjectile(game.collisionChecker().checkEntity(this, game.world().projectiles));
        hitTileInFront();

        worldX = originalX;
        worldY = originalY;
        solidArea = originalArea;
    }

    // The tile at the far edge of the weapon's reach: a tree or a rock right in front of the player
    private void hitTileInFront() {
        Box reach = solidBoxInWorld();
        int x = reach.x() + reach.width() / 2 + direction.dx() * (reach.width() / 2);
        int y = reach.y() + reach.height() / 2 + direction.dy() * (reach.height() / 2);
        int tile = game.dimensions().tileSize();
        combat.damageTile(Math.floorDiv(x - Math.max(direction.dx(), 0), tile),
                Math.floorDiv(y - Math.max(direction.dy(), 0), tile), swings);
    }

    public void interactWithNpc(int index) {
        if (enterPressed && index != CollisionChecker.NO_HIT) {
            attackCanceled = true;
            game.world().npcsHere()[index].speak();
        }
    }

    /**
     * Adds experience (for killing a monster) and levels up if it is enough.
     *
     * @param amount &gt;= 0
     * @throws IllegalArgumentException if amount is negative
     */
    public void gainExp(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Experience gained must not be negative: " + amount);
        }
        exp += amount;
        checkLevelUp();
    }

    public void checkLevelUp() {
        CharacterProgress progress = progress();
        if (!surroundings.levelingRules().canLevelUp(progress)) {
            return;
        }

        applyProgress(surroundings.levelingRules().levelUp(progress));
        attack = calculateAttack();
        defense = calculateDefense();

        events().playSound(SoundId.LEVEL_UP);
        events().showDialogue(GameText.LEVEL_UP.formatted(level));
    }

    /** @return level, experience, maximum life, strength and dexterity, as they are now */
    public CharacterProgress progress() {
        return new CharacterProgress(
                new Experience(level, exp, nextLevelExp),
                new CoreStats(life().max(), strength, dexterity));
    }

    private void applyProgress(CharacterProgress progress) {
        level = progress.experience().level();
        exp = progress.experience().exp();
        nextLevelExp = progress.experience().nextLevelExp();
        life().changeMax(progress.stats().maxLife());
        strength = progress.stats().strength();
        dexterity = progress.stats().dexterity();
    }

    /**
     * Uses the item in that inventory slot: each kind of item decides what
     * that means (see {@link Item#useFromInventory}). Does nothing if the slot is empty.
     *
     * @param itemIndex position in the inventory, &gt;= 0
     * @throws BusinessException CANNOT_USE if the item has no use
     */
    public void selectItem(int itemIndex) {
        if (inventory().hasItemAt(itemIndex)) {
            inventory().get(itemIndex).useFromInventory(this);
        }
    }

    /**
     * Leaves one of the things of that slot on the floor; if it is the one in
     * use, it is put away first. Does nothing if the slot is empty.
     *
     * @param itemIndex position in the inventory, &gt;= 0
     */
    public void dropFromBag(int itemIndex) {
        if (!inventory().hasItemAt(itemIndex)) {
            return;
        }
        Item chosen = inventory().get(itemIndex);
        if (chosen.amount() == 1) {
            putAway(chosen);
        }
        Item left = ItemBag.takeOut(inventory(), chosen, new ItemCatalog(events()));
        if (hands.putDown(left)) {
            events().playSound(SoundId.BLOCK);
            events().showMessage(GameText.ITEM_LEFT.formatted(left.name()));
        } else {
            ItemBag.store(inventory(), left);
            events().showMessage(GameText.NO_ROOM_ON_THE_FLOOR.text());
        }
    }

    private void putAway(Item item) {
        if (item == equipment.weapon()) {
            equip(new BareHands(events()));
        } else if (item == equipment.shield()) {
            equip(new NoShield(events()));
        } else if (item instanceof BulletproofVest vest && isEquipped(vest)) {
            equipment.wear(vest);
        } else if (item instanceof Boots boots && isEquipped(boots)) {
            equipment.wear(boots);
        }
    }

    /** Takes this weapon in hand: attack, reach and swing images change. */
    @Override
    public void equip(Weapon weapon) {
        equipment.equip(weapon);
        updateSpeed();
        attack = calculateAttack();
        useAttackSprites();
    }

    /** Takes this shield in hand: defense changes. */
    @Override
    public Weapon weapon() {
        return equipment.weapon();
    }

    /** Chooses other bullets for the gun in hand, among the special ones carried, and says which. */
    public void changeRounds() {
        if (!(equipment.weapon() instanceof Gun gun) || !gun.takesSpecialRounds()) {
            events().showMessage(GameText.NO_ROUNDS_FOR_IT.text());
            return;
        }
        loadOthers();
        events().showMessage(GameText.roundsLoaded(loadedRound(gun)));
    }

    /** The guns fire the next kind of special rounds carried from now on; after the last, the usual ones. */
    public void loadOthers() {
        magazine.next(pouch);
        events().playSound(SoundId.CURSOR);
    }

    /**
     * @param gun the gun, not null
     * @return what it would fire now: the special rounds chosen while there are some, or its usual ones
     */
    public Ammo loadedRound(Gun gun) {
        return gun.takesSpecialRounds() ? magazine.special(pouch).orElse(gun.ammo()) : gun.ammo();
    }

    @Override
    public void equip(Shield shield) {
        equipment.equip(shield);
        defense = calculateDefense();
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

    /** How the player hurts things and gets hurt. */
    public PlayerCombat combat() {
        return combat;
    }

    /** The weapon and shield in hand. */
    public Equipment equipment() {
        return equipment;
    }

    /**
     * A speed tonic: the player runs twice as fast for a while.
     *
     * @param frames how long, &gt;= 1 (60 a second)
     * @throws IllegalArgumentException if frames is less than 1
     */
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
        int base = swimming ? SWIM_SPEED : defaultSpeed - Math.max(load, equipment.weapon().slowdown());
        speed = base + (haste.isActive() ? HASTE_BONUS : 0) - (hunger.isStarving() ? STARVING_SLOWDOWN : 0);
    }

    /** @return the stones, bottles and bullets carried */
    @Override
    public Pouch pouch() {
        return pouch;
    }

    /** @return small stones carried, 0..99 */
    public int stones() {
        return pouch.count(Ammo.STONE);
    }

    /**
     * Picks up stones (from a broken rock); more than 99 are left behind.
     *
     * @param amount &gt;= 0
     * @throws IllegalArgumentException if amount is negative
     */
    public void addStones(int amount) {
        pouch.add(Ammo.STONE, amount);
    }

    /**
     * Uses up stones (thrown).
     *
     * @param amount 0..stones()
     * @throws IllegalArgumentException if amount is negative or more than carried
     */
    public void useStones(int amount) {
        pouch.use(Ammo.STONE, amount);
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

    /**
     * Sets level, experience, strength and dexterity (used when loading a
     * saved game); attack and defense are worked out again.
     */
    public void setProgress(CharacterProgress progress) {
        applyProgress(progress);
        attack = calculateAttack();
        defense = calculateDefense();
    }

    @Override
    public boolean isEquipped(Item item) {
        return equipment.isEquipped(item);
    }

}