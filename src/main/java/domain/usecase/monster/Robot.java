package domain.usecase.monster;

import java.util.List;

import domain.model.geometry.Box;
import domain.model.hack.HackOrder;
import domain.usecase.entity.SpriteSet;
import domain.usecase.entity.Surroundings;
import domain.usecase.hack.Hackable;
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
 * A phone can get into it while it has not noticed the player.
 */
public class Robot extends Monster implements Hackable {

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

    // From the order to blow up until it begins to beep; with the beeps, three seconds
    private static final int OVERLOAD_FRAMES = 3 * 60 - ExplodingDeath.FUSE_FRAMES;

    private static final String ALLY_SPRITES = "monster/robot_ally";
    // As an ally it hurries to keep up with the player
    private static final int ALLY_SPEED = 3;
    /** Frames it fights for the player before it starts again as an enemy. */
    public static final int ALLY_FRAMES = 20 * 60;

    private final HunterBrain ownBrain;
    private int allyFrames;
    private int overloadFrames;

    public Robot(Surroundings game) {
        this(game, new HunterBrain(SENSES, new WanderBrain(RANDOM, LASER_ONE_IN)));
    }

    private Robot(Surroundings game, HunterBrain brain) {
        super(game, brain);
        ownBrain = brain;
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

    // ------------------------------------------------------------------
    // Hacked with a phone
    // ------------------------------------------------------------------

    private boolean thinksForItself() {
        return brain() == ownBrain;
    }

    @Override
    public boolean canBeHacked() {
        return alive && !dying && thinksForItself();
    }

    // Knocked out by a stone it notices nothing
    @Override
    public boolean isOnGuard() {
        return ownBrain.isChasing() && !isStunned();
    }

    @Override
    public boolean isHostile() {
        return thinksForItself();
    }

    @Override
    public void connect() {
        useBrain(Monster::holdStill);
        speech().say(GameText.ROBOT_CONNECTED);
    }

    @Override
    public void disconnect(boolean alarmed) {
        useBrain(ownBrain);
        if (alarmed) {
            stun(0);
            ownBrain.hurt(this);
            speech().say(GameText.ROBOT_INTRUDER);
        }
    }

    @Override
    public void obey(HackOrder order) {
        switch (order) {
            case ALLY -> becomeAlly();
            case SHUT_DOWN -> {
                useDeath(new ShutDownDeath());
                breakDown();
            }
            case OVERLOAD -> {
                overloadFrames = OVERLOAD_FRAMES;
                speech().say(GameText.ROBOT_OVERLOAD);
            }
        }
    }

    private void becomeAlly() {
        allyFrames = ALLY_FRAMES;
        useBrain(new AllyBrain());
        walkAs(ALLY_SPRITES, ALLY_SPEED);
        speech().say(GameText.ROBOT_ALLY);
    }

    // Its own program starts again
    private void reboot() {
        useBrain(ownBrain);
        walkAs(SPRITES, SPEED);
        speech().say(GameText.ROBOT_REBOOTED);
    }

    private void walkAs(String sprites, int pace) {
        useWalkSprites(sprites);
        defaultSpeed = pace;
        speed = pace;
    }

    @Override
    public boolean isOnPlayersSide() {
        return allyFrames > 0;
    }

    // Under control it stays with the player also at night
    @Override
    public boolean comesOutAtNight() {
        return !thinksForItself();
    }

    private void breakDown() {
        life().drain(life().current());
        game.player().combat().defeat(this);
    }

    @Override
    public void update() {
        super.update();
        if (overloadFrames > 0 && --overloadFrames == 0) {
            breakDown();
        }
        if (allyFrames > 0 && --allyFrames == 0) {
            reboot();
        }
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
