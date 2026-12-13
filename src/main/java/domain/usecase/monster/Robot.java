package domain.usecase.monster;

import domain.model.geometry.Box;
import domain.usecase.GameContext;
import domain.usecase.item.AmmoBox;
import domain.usecase.item.MoneyCard;
import domain.usecase.projectile.Laser;
import domain.usecase.text.GameText;

/**
 * A guard of metal: it shoots its laser at a player lined up with it and is
 * hard to hurt. Being metal, a bottle does not make it dizzy (a stone still
 * knocks it out).
 */
public class Robot extends Monster {

    private static final String SPRITES = "monster/robot";
    private static final int SPEED = 2;
    private static final int MAX_LIFE = 8;
    private static final int ATTACK = 2;
    private static final int DEFENSE = 2;
    private static final int EXP_REWARD = 6;
    private static final Box SOLID_AREA = new Box(10, 16, 28, 30);
    // It sees the player 6 tiles away, gives up at 10 and aims its laser up to 7 tiles
    private static final HunterSenses SENSES = new HunterSenses(6, 10, 7, 0);
    // While on watch it fires now and then wherever it faces
    private static final int LASER_ONE_IN = 240;
    // Every robot carries a money card of $50 to $200; some also carry ammo
    private static final int MOST_CARD_UNITS = 4;
    private static final int ROLL_SIDES = 100;
    private static final int AMMO_BELOW = 35;

    public Robot(GameContext game) {
        super(game, new HunterBrain(SENSES, new WanderBrain(RANDOM, LASER_ONE_IN)));
        name = GameText.ROBOT;
        defaultSpeed = SPEED;
        speed = defaultSpeed;
        life().resetTo(MAX_LIFE);
        attack = ATTACK;
        defense = DEFENSE;
        exp = EXP_REWARD;
        projectile = new Laser(game);
        solidArea = SOLID_AREA;
        useWalkSprites(SPRITES);
    }

    // Metal does not get dizzy
    @Override
    public void makeDizzy(int frames) {
        // Nothing happens
    }

    @Override
    public void dropLoot() {
        // The card last, so it is drawn on top of the ammo
        if (RANDOM.nextInt(ROLL_SIDES) < AMMO_BELOW) {
            dropItem(new AmmoBox(game));
        }
        dropMoney(new MoneyCard(game), 1 + RANDOM.nextInt(MOST_CARD_UNITS));
    }
}
