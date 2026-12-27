package domain.usecase.entity;

import java.util.List;

import domain.model.character.CharacterProgress;
import domain.model.character.CoreStats;
import domain.model.character.Experience;
import domain.model.character.Pouch;
import domain.model.character.TimedEffect;
import domain.model.character.Wallet;
import domain.model.exceptions.BusinessException;
import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.usecase.item.Flashlight;
import domain.usecase.item.Gun;
import domain.usecase.item.Item;
import domain.usecase.item.ItemUser;
import domain.usecase.item.Key;
import domain.usecase.item.NormalSword;
import domain.usecase.item.Overheat;
import domain.usecase.item.Shield;
import domain.usecase.item.SwingTiming;
import domain.usecase.item.Weapon;
import domain.usecase.item.WoodShield;
import domain.usecase.projectile.Bottle;
import domain.usecase.projectile.Bullet;
import domain.usecase.projectile.Fireball;
import domain.usecase.projectile.Stone;
import domain.usecase.text.GameText;
import domain.usecase.world.CollisionChecker;

public class Player extends Entity implements ItemUser {

    private static final String WALK_SPRITES = "player/boy";
    private static final int WALK_ANIMATION_FRAMES = 13;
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
    private static final Box SOLID_AREA = new Box(12, 16, 24, 30);
    // Attack sprites are two tiles long in the direction of the swing
    private static final int ATTACK_SPRITE_TILES = 2;

    // Enter was pressed this frame (set by PlayInput, consumed by the player and the map events)
    public boolean enterPressed;

    public final int screenX;
    public final int screenY;
    public boolean attackCanceled = false;
    private final PlayerSurroundings surroundings;
    private Equipment equipment;
    // The last item the player could not pick up: it is not offered again until the player steps off it
    private Item refusedItem;
    private Wallet wallet;
    private final PlayerCombat combat;
    private final ShieldGuard guard = new ShieldGuard();
    // Each swing of the weapon gets a new number: a tree takes one hit per swing
    private int swings;
    // Stones (G), bottles (B) and bullets carried
    private final Pouch pouch = new Pouch();
    // A speed tonic (blue potion) at work
    private boolean swimming;
    private final TimedEffect haste = new TimedEffect();
    private final Stone stone;
    private final Bottle bottle;

    public Player(PlayerSurroundings game) {
        super(game);
        surroundings = game;
        type = EntityType.PLAYER;

        screenX = (game.dimensions().screenWidth() - game.dimensions().tileSize()) / 2;
        screenY = (game.dimensions().screenHeight() - game.dimensions().tileSize()) / 2;

        solidArea = SOLID_AREA;
        combat = new PlayerCombat(game, this);
        stone = new Stone(game);
        bottle = new Bottle(game);

        setDefaultValues();
        useWalkSprites(WALK_SPRITES);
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
        haste.stop();
        guard.lower();
        attack = calculateAttack();
        defense = calculateDefense();
    }

    public void setDefaultPositions() {
        worldX = game.dimensions().tileSize() * START_COL;
        worldY = game.dimensions().tileSize() * START_ROW;
        direction = Direction.DOWN;
    }

    public void restoreLifeAndMana() {
        life().refill();
        mana().refill();
        invincible = false;
    }

    public void setItems() {
        inventory().clear();
        inventory().add(equipment.weapon());
        inventory().add(equipment.shield());
        inventory().add(new Key(events()));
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
        useAttackSprites(equipment.weapon().attackSprites());
    }

    // Up and down swings are taller than a tile, left and right ones are wider
    private void useAttackSprites(String name) {
        attackUp1 = new Sprite(name + UP_1, 1, ATTACK_SPRITE_TILES);
        attackUp2 = new Sprite(name + UP_2, 1, ATTACK_SPRITE_TILES);
        attackDown1 = new Sprite(name + DOWN_1, 1, ATTACK_SPRITE_TILES);
        attackDown2 = new Sprite(name + DOWN_2, 1, ATTACK_SPRITE_TILES);
        attackLeft1 = new Sprite(name + LEFT_1, ATTACK_SPRITE_TILES, 1);
        attackLeft2 = new Sprite(name + LEFT_2, ATTACK_SPRITE_TILES, 1);
        attackRight1 = new Sprite(name + RIGHT_1, ATTACK_SPRITE_TILES, 1);
        attackRight2 = new Sprite(name + RIGHT_2, ATTACK_SPRITE_TILES, 1);
    }

    @Override
    public void update() {
        speech().tick();
        updateSwimming();
        if (attacking) {
            updateAttack();
        } else if (surroundings.input().isHeld(GameAction.GUARD) && !swimming) {
            holdShield();
        } else {
            guard.lower();
            if (isMoveOrActionRequested()) {
                moveOrAct();
            }
        }

        coolTools();
        haste.tick();
        updateSpeed();
        if (!swimming) {
            useRangedWeapons();
        }
        updateInvincibility(INVINCIBLE_FRAMES);
        tickShotCooldown();
        checkGameOver();
    }

    private void useRangedWeapons() {
        keepShootingIfAutomatic();
        tryShootProjectile();
        tryThrow(GameAction.THROW, stone);
        tryThrow(GameAction.THROW_BOTTLE, bottle);
    }

    @Override
    public boolean canSwim() {
        return true;
    }

    /** @return true if a flashlight is carried: it lights itself in the dark */
    public boolean hasFlashlight() {
        return inventory().items().stream().anyMatch(Flashlight.class::isInstance);
    }

    /** @return true while in the water: slow, and with no weapon, shield or throw */
    public boolean isSwimming() {
        return swimming;
    }

    // In the water when the middle of the feet is on a water tile; jumping in splashes
    private void updateSwimming() {
        Box feet = solidBoxInWorld();
        int tile = game.dimensions().tileSize();
        boolean inWater = game.tileMap().isWater(game.world().currentMap(),
                (feet.x() + feet.width() / 2) / tile, (feet.y() + feet.height() / 2) / tile);
        if (inWater && !swimming) {
            events().playSound(SoundId.SPLASH);
            events().showMessage(GameText.SWIMMING);
            guard.lower();
        }
        swimming = inWater;
    }

    private boolean isMoveOrActionRequested() {
        return surroundings.input().isHeld(GameAction.UP) || surroundings.input().isHeld(GameAction.DOWN)
                || surroundings.input().isHeld(GameAction.LEFT) || surroundings.input().isHeld(GameAction.RIGHT)
                || enterPressed;
    }

    // Walk with W/A/S/D; Enter talks, attacks or interacts instead of walking
    private void moveOrAct() {
        updateDirectionFromKeys();
        checkCollisionsAndInteractions();

        if (!collisionOn && !enterPressed) {
            moveForward(direction);
        }

        startAttackIfRequested();
        animateWalk(WALK_ANIMATION_FRAMES);
    }

    // Space held: the shield stays up and the player stands still, but can turn to face a monster
    private void holdShield() {
        guard.hold();
        updateDirectionFromKeys();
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
        pickUpObject(game.collisionChecker().checkObject(this, true));
        interactWithNpc(game.collisionChecker().checkEntity(this, game.world().npcs));
        combat.contactMonster(game.collisionChecker().checkEntity(this, game.world().monsters));
        game.collisionChecker().checkEntity(this, game.world().interactiveTiles);
        surroundings.checkMapEvents();
    }

    private void startAttackIfRequested() {
        if (swimming) {
            // No weapon works in the water
            enterPressed = false;
            attackCanceled = false;
            return;
        }
        if (enterPressed && !attackCanceled && equipment.weapon() instanceof Gun gun) {
            shoot(gun, true);
        } else if (enterPressed && !attackCanceled && equipment.weapon().isHot()) {
            events().showMessage(GameText.CHAINSAW_HOT);
        } else if (enterPressed && !attackCanceled) {
            events().playSound(SoundId.SWING_WEAPON);
            attacking = true;
            swings++;
            spriteCounter = 0;
        }
        attackCanceled = false;
        enterPressed = false;
    }

    // Holding Enter with the machine gun: a new shot as soon as the last one's recoil ends
    private void keepShootingIfAutomatic() {
        boolean holding = surroundings.input().isHeld(GameAction.CONFIRM) && !attacking && !guard.isUp();
        if (holding && equipment.weapon() instanceof Gun gun && gun.isAutomatic()) {
            shoot(gun, false);
        }
    }

    /**
     * One bullet out of the pouch, flying the way the player faces; the
     * player shows the gun's recoil meanwhile. Without bullets nothing comes
     * out: a key press only makes the click of an empty gun and says so.
     */
    private void shoot(Gun gun, boolean pressedNow) {
        if (pouch.count(Ammo.BULLET) == 0) {
            if (pressedNow) {
                events().playSound(SoundId.DRY_FIRE);
                sayOneOf(GameText.NO_BULLETS_LINES);
            }
            return;
        }
        pouch.use(Ammo.BULLET, 1);
        fireProjectile(new Bullet(game, attack, gun.knockBackPower()));
        events().playSound(SoundId.GUNSHOT);
        attacking = true;
        spriteCounter = 0;
    }

    // Hot tools cool down, in hand or in the bag
    // Hot tools cool down; in the rain, twice as fast
    private void coolTools() {
        int ticks = surroundings.isRainingHere() || swimming ? 2 : 1;
        for (int i = 0; i < ticks; i++) {
            coolToolsOnce();
        }
    }

    private void coolToolsOnce() {
        equipment.weapon().overheat().ifPresent(Overheat::tick);
        for (Item item : inventory().items()) {
            if (item instanceof Weapon weapon && weapon != equipment.weapon()) {
                weapon.overheat().ifPresent(Overheat::tick);
            }
        }
    }

    private void tryShootProjectile() {
        boolean ready = !projectile.alive && shotAvailableCounter == SHOT_COOLDOWN_FRAMES;
        boolean wantsToShoot = surroundings.input().isHeld(GameAction.SHOOT) && !guard.isUp();
        if (wantsToShoot && ready && projectile.haveResource(this)) {
            fireProjectile();
            projectile.subtractResource(this);
            events().playSound(SoundId.BURNING);
        }
    }

    // G throws a stone, B a bottle: one at a time, sharing the wait with the fireball
    private void tryThrow(GameAction key, Projectile thrown) {
        boolean ready = !thrown.alive && shotAvailableCounter == SHOT_COOLDOWN_FRAMES;
        boolean wantsToThrow = surroundings.input().isHeld(key) && !guard.isUp();
        if (wantsToThrow && ready && thrown.haveResource(this)) {
            fireProjectile(thrown);
            thrown.subtractResource(this);
            events().playSound(SoundId.SWING_WEAPON);
        }
    }

    private void checkGameOver() {
        if (life().isEmpty()) {
            events().gameOver();
        }
    }

    /**
     * One swing of the weapon: it winds up, then hits everything in front of
     * the player until the swing ends. Heavy weapons take longer (see
     * {@link Weapon#swingTiming()}).
     */
    public void updateAttack() {
        spriteCounter++;
        SwingTiming timing = equipment.weapon().swingTiming();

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
        int originalX = worldX;
        int originalY = worldY;
        Box originalArea = solidArea;

        worldX += direction.dx() * attackArea.width();
        worldY += direction.dy() * attackArea.height();
        solidArea = solidArea.resized(attackArea.width(), attackArea.height());

        combat.damageMonster(game.collisionChecker().checkEntity(this, game.world().monsters),
                new PlayerCombat.Hit(attack, equipment.weapon().knockBackPower()));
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

    public void pickUpObject(int index) {
        if (index == CollisionChecker.NO_HIT) {
            refusedItem = null;
            return;
        }
        Item[] objects = game.world().objectsHere();
        Item item = objects[index];
        if (item == refusedItem) {
            return; // Already told the player; do not repeat it every frame
        }
        try {
            if (item.pickUp(this)) {
                objects[index] = null;
            } else if (enterPressed && item.interact(this)) {
                attackCanceled = true;
            }
        } catch (BusinessException e) {
            // The item stays on the map: the player can come back for it
            refusedItem = item;
            events().showMessage(e.getMessage());
        }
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
    public void equip(Shield shield) {
        equipment.equip(shield);
        defense = calculateDefense();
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
    @Override
    public void hasten(int frames) {
        haste.start(frames);
        updateSpeed();
    }

    /** @return the speed tonic: whether it is at work and how much of it is left */
    public TimedEffect haste() {
        return haste;
    }

    // Heavy weapons slow the player down; a speed tonic makes them faster
    private void updateSpeed() {
        int base = swimming ? SWIM_SPEED : defaultSpeed - equipment.weapon().slowdown();
        speed = base + (haste.isActive() ? HASTE_BONUS : 0);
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