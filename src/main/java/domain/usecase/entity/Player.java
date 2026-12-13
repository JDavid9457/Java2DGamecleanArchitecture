package domain.usecase.entity;

import domain.model.character.CharacterProgress;
import domain.model.character.CoreStats;
import domain.model.character.Experience;
import domain.model.character.Wallet;
import domain.model.exceptions.BusinessException;
import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.usecase.GameContext;
import domain.usecase.item.Item;
import domain.usecase.item.Key;
import domain.usecase.item.NormalSword;
import domain.usecase.item.Shield;
import domain.usecase.item.Weapon;
import domain.usecase.item.WoodShield;
import domain.usecase.projectile.Fireball;
import domain.usecase.text.GameText;
import domain.usecase.world.CollisionChecker;

public class Player extends Entity {

    private static final String WALK_SPRITES = "player/boy";
    private static final int WALK_ANIMATION_FRAMES = 13;
    private static final int INVINCIBLE_FRAMES = 60;
    private static final int ATTACK_WIND_UP_FRAMES = 5;
    private static final int ATTACK_END_FRAME = 25;

    // Where a new game starts (world map tile)
    private static final int START_COL = 23;
    private static final int START_ROW = 21;
    private static final int SPEED = 4;
    private static final int START_MAX_LIFE = 6;
    private static final int START_MAX_MANA = 4;
    private static final int START_NEXT_LEVEL_EXP = 5;
    private static final int START_COINS = 800;
    private static final Box SOLID_AREA = new Box(12, 16, 24, 30);
    // Attack sprites are two tiles long in the direction of the swing
    private static final int ATTACK_SPRITE_TILES = 2;

    // Enter was pressed this frame (set by PlayInput, consumed by the player and the map events)
    public boolean enterPressed;

    public final int screenX;
    public final int screenY;
    public boolean attackCanceled = false;
    private Equipment equipment;
    // The last item the player could not pick up: it is not offered again until the player steps off it
    private Item refusedItem;
    private Wallet wallet;

    public Player(GameContext game) {
        super(game);
        type = EntityType.PLAYER;

        screenX = (game.dimensions.screenWidth() - game.dimensions.tileSize()) / 2;
        screenY = (game.dimensions.screenHeight() - game.dimensions.tileSize()) / 2;

        solidArea = SOLID_AREA;

        setDefaultValues();
        useWalkSprites(WALK_SPRITES);
        useAttackSprites();
        setItems();
    }

    public void setDefaultValues() {
        worldX = game.dimensions.tileSize() * START_COL;
        worldY = game.dimensions.tileSize() * START_ROW;
        game.world.currentMap = 0;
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
        equipment = new Equipment(new NormalSword(game), new WoodShield(game));
        projectile = new Fireball(game);
        attack = calculateAttack();
        defense = calculateDefense();
    }

    public void setDefaultPositions() {
        worldX = game.dimensions.tileSize() * START_COL;
        worldY = game.dimensions.tileSize() * START_ROW;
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
        inventory().add(new Key(game));
    }

    public int calculateAttack() {
        attackArea = equipment.weapon().attackArea;

        return attack = game.combatRules.attackPower(strength, equipment.weapon().attackValue());
    }

    public int calculateDefense() {
        return defense = game.combatRules.defensePower(dexterity, equipment.shield().defenseValue());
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
        if (attacking) {
            updateAttack();
        } else if (isMoveOrActionRequested()) {
            moveOrAct();
        }

        tryShootProjectile();
        updateInvincibility(INVINCIBLE_FRAMES);
        tickShotCooldown();
        checkGameOver();
    }

    private boolean isMoveOrActionRequested() {
        return game.input.isHeld(GameAction.UP) || game.input.isHeld(GameAction.DOWN)
                || game.input.isHeld(GameAction.LEFT) || game.input.isHeld(GameAction.RIGHT)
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

    private void updateDirectionFromKeys() {
        if (game.input.isHeld(GameAction.UP)) {
            direction = Direction.UP;
        } else if (game.input.isHeld(GameAction.DOWN)) {
            direction = Direction.DOWN;
        } else if (game.input.isHeld(GameAction.LEFT)) {
            direction = Direction.LEFT;
        } else if (game.input.isHeld(GameAction.RIGHT)) {
            direction = Direction.RIGHT;
        }
    }

    private void checkCollisionsAndInteractions() {
        collisionOn = false;
        game.collisionChecker.checkTile(this);
        pickUpObject(game.collisionChecker.checkObject(this, true));
        interactWithNpc(game.collisionChecker.checkEntity(this, game.world.npcs));
        contactMonster(game.collisionChecker.checkEntity(this, game.world.monsters));
        game.collisionChecker.checkEntity(this, game.world.interactiveTiles);
        game.eventHandler().checkEvent();
    }

    private void startAttackIfRequested() {
        if (enterPressed && !attackCanceled) {
            events().playSound(SoundId.SWING_WEAPON);
            attacking = true;
            spriteCounter = 0;
        }
        attackCanceled = false;
        enterPressed = false;
    }

    private void tryShootProjectile() {
        boolean ready = !projectile.alive && shotAvailableCounter == SHOT_COOLDOWN_FRAMES;
        if (game.input.isHeld(GameAction.SHOOT) && ready && projectile.haveResource(this)) {
            fireProjectile();
            projectile.subtractResource(this);
            events().playSound(SoundId.BURNING);
        }
    }

    private void checkGameOver() {
        if (life().isEmpty()) {
            events().gameOver();
        }
    }

    /**
     * One swing of the weapon: frames 1-5 wind up, frames 6-25 hit everything
     * in front of the player, then the attack ends.
     */
    public void updateAttack() {
        spriteCounter++;

        if (spriteCounter <= ATTACK_WIND_UP_FRAMES) {
            spriteFrame = FIRST_FRAME;
        } else if (spriteCounter <= ATTACK_END_FRAME) {
            spriteFrame = SECOND_FRAME;
            hitWithWeapon();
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

        damageMonster(game.collisionChecker.checkEntity(this, game.world.monsters), attack, equipment.weapon().knockBackPower);
        damageInteractiveTile(game.collisionChecker.checkEntity(this, game.world.interactiveTiles));
        damageProjectile(game.collisionChecker.checkEntity(this, game.world.projectiles));

        worldX = originalX;
        worldY = originalY;
        solidArea = originalArea;
    }

    public void pickUpObject(int index) {
        if (index == CollisionChecker.NO_HIT) {
            refusedItem = null;
            return;
        }
        Item[] objects = game.world.objects[game.world.currentMap];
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
        if (game.player().enterPressed == true) {
            if (index != CollisionChecker.NO_HIT) {
                attackCanceled = true;
                game.world.npcs[game.world.currentMap][index].speak();
            }
        }
    }

    public void contactMonster(int index) {
        if (index != CollisionChecker.NO_HIT) {
            if (invincible == false && game.world.monsters[game.world.currentMap][index].dying == false) {
                events().playSound(SoundId.RECEIVE_DAMAGE);

                life().drain(game.combatRules.damage(game.world.monsters[game.world.currentMap][index].attack, defense));
                invincible = true;
            }
        }
    }

    public void damageMonster(int index, int attack, int knockBackPower) {
        if (index == CollisionChecker.NO_HIT) {
            return;
        }

        Entity monster = game.world.monsters[game.world.currentMap][index];
        if (monster.invincible) {
            return;
        }

        events().playSound(SoundId.HIT_MONSTER);
        if (knockBackPower > 0) {
            knockBack(monster, knockBackPower);
        }

        int damage = game.combatRules.damage(attack, monster.defense);
        monster.life().drain(damage);
        events().showMessage(GameText.DAMAGE_DEALT.formatted(damage));
        monster.invincible = true;
        monster.damageReaction();

        if (monster.life().isEmpty()) {
            killMonster(monster);
        }
    }

    private void killMonster(Entity monster) {
        monster.dying = true;
        events().showMessage(GameText.KILLED.formatted(monster.name));
        events().showMessage(GameText.EXP_GAINED.formatted(monster.exp));
        exp += monster.exp;
        checkLevelUp();
    }

    public void knockBack(Entity entity, int knockBackPower) {
        entity.direction = direction;
        entity.speed += knockBackPower;
        entity.knockBack = true;
    }

    public void damageInteractiveTile(int index) {
        if (index != CollisionChecker.NO_HIT && game.world.interactiveTiles[game.world.currentMap][index].destructible == true
                && game.world.interactiveTiles[game.world.currentMap][index].isCorrectItem(this) == true
                && game.world.interactiveTiles[game.world.currentMap][index].invincible == false) {
            game.world.interactiveTiles[game.world.currentMap][index].playSe();
            game.world.interactiveTiles[game.world.currentMap][index].life().drain(1);
            game.world.interactiveTiles[game.world.currentMap][index].invincible = true;

            generateParticle(game.world.interactiveTiles[game.world.currentMap][index], game.world.interactiveTiles[game.world.currentMap][index]);

            if (game.world.interactiveTiles[game.world.currentMap][index].life().isEmpty()) {
                game.world.interactiveTiles[game.world.currentMap][index] = game.world.interactiveTiles[game.world.currentMap][index].getDestroyedForm();
            }
        }
    }

    public void damageProjectile(int index) {
        if (index != CollisionChecker.NO_HIT) {
            Entity projectile = game.world.projectiles[game.world.currentMap][index];
            projectile.alive = false;
            generateParticle(projectile, projectile);
        }
    }

    public void checkLevelUp() {
        CharacterProgress progress = currentProgress();
        if (!game.levelingRules.canLevelUp(progress)) {
            return;
        }

        applyProgress(game.levelingRules.levelUp(progress));
        attack = calculateAttack();
        defense = calculateDefense();

        events().playSound(SoundId.LEVEL_UP);
        events().showDialogue(GameText.LEVEL_UP.formatted(level));
    }

    private CharacterProgress currentProgress() {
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
    public void equip(Weapon weapon) {
        equipment.equip(weapon);
        attack = calculateAttack();
        useAttackSprites();
    }

    /** Takes this shield in hand: defense changes. */
    public void equip(Shield shield) {
        equipment.equip(shield);
        defense = calculateDefense();
    }

    /** The weapon and shield in hand. */
    public Equipment equipment() {
        return equipment;
    }

    /** The coins the player carries. */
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