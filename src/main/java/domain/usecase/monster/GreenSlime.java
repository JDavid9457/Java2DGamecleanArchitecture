package domain.usecase.monster;

import domain.model.geometry.Box;
import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.entity.EntityType;
import domain.usecase.item.BronzeCoin;
import domain.usecase.item.Heart;
import domain.usecase.item.ManaCrystal;
import domain.usecase.projectile.Rock;
import domain.usecase.text.GameText;

/** Slow monster that wanders around and sometimes throws rocks. */
public class GreenSlime extends Entity {

    private static final String GREEN_SLIME_SPRITES = "monster/greenslime";
    private static final int SPEED = 1;
    private static final int MAX_LIFE = 4;
    private static final int ATTACK = 2;
    private static final int DEFENSE = 0;
    private static final int EXP_REWARD = 2;
    private static final Box SOLID_AREA = new Box(3, 18, 42, 30);

    // One chance in this many, each frame, of throwing a rock
    private static final int ROCK_ONE_IN = 100;

    // Loot: a roll from 1 to 100. Below 50 a coin, below 75 a heart, below 100 a crystal, 100 nothing
    private static final int ROLL_SIDES = 100;
    private static final int COIN_BELOW = 50;
    private static final int HEART_BELOW = 75;
    private static final int CRYSTAL_BELOW = 100;

    public GreenSlime(GameContext game) {
        super(game);
        type = EntityType.MONSTER;
        name = GameText.GREEN_SLIME;
        defaultSpeed = SPEED;
        speed = defaultSpeed;
        life().resetTo(MAX_LIFE);
        attack = ATTACK;
        defense = DEFENSE;
        exp = EXP_REWARD;
        projectile = new Rock(game);
        solidArea = SOLID_AREA;
        useFrontSprites(GREEN_SLIME_SPRITES);
    }

    @Override
    public void setAction() {
        wanderRandomly();
        throwRockSometimes();
    }

    private void throwRockSometimes() {
        boolean wantsToShoot = RANDOM.nextInt(ROCK_ONE_IN) == 0;
        if (wantsToShoot && !projectile.alive && shotAvailableCounter == SHOT_COOLDOWN_FRAMES) {
            fireProjectile();
        }
    }

    // When hit, it turns to run away in the direction it was pushed
    @Override
    public void damageReaction() {
        actionLockCounter = 0;
        direction = game.player().direction;
    }

    @Override
    public void dropLoot() {
        int roll = RANDOM.nextInt(ROLL_SIDES) + 1;
        if (roll < COIN_BELOW) {
            dropItem(new BronzeCoin(game));
        } else if (roll < HEART_BELOW) {
            dropItem(new Heart(game));
        } else if (roll < CRYSTAL_BELOW) {
            dropItem(new ManaCrystal(game));
        }
    }
}
