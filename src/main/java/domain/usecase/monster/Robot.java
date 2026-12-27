package domain.usecase.monster;

import java.util.List;

import domain.model.geometry.Box;
import domain.usecase.entity.SpriteSet;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.AmmoBox;
import domain.usecase.item.BluePotion;
import domain.usecase.item.ManaCrystal;
import domain.usecase.item.MoneyCard;
import domain.usecase.item.RedPotion;
import domain.usecase.projectile.Laser;
import domain.usecase.text.GameText;

/**
 * A guard of metal: it shoots its laser at a player lined up with it and is
 * hard to hurt. Being metal, a bottle does not make it dizzy (a stone still
 * knocks it out). Broken, it beeps for a second and blows up.
 */
public class Robot extends Monster {

    private static final String SPRITES = "monster/robot";
    private static final String LIT_SPRITES = "monster/robot_lit";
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
    // What a robot may carry: money cards ($50 to $200), potions...; one in five a card of $200 to $1000
    private static final LootTable LOOT = new LootTable()
            .add(4, LootTable.money(MoneyCard::new, 4, 1, RANDOM))
            .add(2, RedPotion::new)
            .add(2, BluePotion::new)
            .add(2, AmmoBox::new)
            .add(1, ManaCrystal::new)
            .jackpot(5, LootTable.money(MoneyCard::new, 5, 4, RANDOM));

    public Robot(Surroundings game) {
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
        useDeath(new ExplodingDeath(SpriteSet.walking(SPRITES), SpriteSet.walking(LIT_SPRITES)));
    }

    // Metal does not get dizzy: it only makes fun of the bottle
    @Override
    public void makeDizzy(int frames) {
        speech().say(GameText.ROBOT_NOT_DIZZY);
    }

    @Override
    public void dropLoot() {
        dropFrom(LOOT);
    }

    @Override
    protected List<String> battleCries() {
        return GameText.ROBOT_LINES;
    }
}
