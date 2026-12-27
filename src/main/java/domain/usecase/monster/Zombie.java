package domain.usecase.monster;

import java.util.List;

import domain.model.game.SoundId;
import domain.model.geometry.Box;
import domain.usecase.entity.Entity;
import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Banknote;
import domain.usecase.item.Medkit;
import domain.usecase.text.GameText;

/**
 * Slow and tough: it smells the player from afar and never stops coming, and
 * when it reaches them it bites, and blood flies. In the dark, if the player
 * has no flashlight lit, it sees much farther and runs as fast as they do. The first time it falls it
 * gets back up with half its life; only the second time is it gone for good.
 */
public class Zombie extends Monster {

    private static final String SPRITES = "monster/zombie";
    private static final int SPEED = 1;
    private static final int MAX_LIFE = 10;
    private static final int ATTACK = 3;
    private static final int DEFENSE = 1;
    private static final int EXP_REWARD = 4;
    private static final Box SOLID_AREA = new Box(10, 16, 28, 30);
    // It notices the player 7 tiles away, gives up at 14, throws nothing and never runs away
    private static final HunterSenses SENSES = new HunterSenses(7, 14, 0, 0);
    // In the dark, without a flashlight: it spots the player 12 tiles away, gives up at 20
    private static final HunterSenses NIGHT_SENSES = new HunterSenses(12, 20, 0, 0);
    private static final int NIGHT_SPEED = 4;
    // With the player's flashlight lit it walks round them, 4 tiles away, at the edge of the light
    private static final double LIGHT_EDGE_TILES = 4;
    private static final int STALK_SPEED = 2;
    // At night it is stronger: it bites harder and takes hits better
    private static final int NIGHT_ATTACK = 5;
    private static final int NIGHT_DEFENSE = 2;
    // It has nothing to throw: the idle brain only wanders
    private static final int NEVER = Integer.MAX_VALUE;
    private static final int ROLL_SIDES = 100;
    // Some pocket money: one to three $20 bills
    private static final int MOST_BILLS = 3;
    private static final int BANKNOTE_BELOW = 40;
    private static final int MEDKIT_BELOW = 70;

    // Blood of a bite: big dark drops and small bright ones
    private static final ParticleStyle BIG_BLOOD = new ParticleStyle(0x8A0B0B, 11, 2, 30);
    private static final ParticleStyle SMALL_BLOOD = new ParticleStyle(0xD21E1E, 7, 3, 24);

    private final MonsterBrain dayBrain = brain();
    private final MonsterBrain nightBrain = new HunterBrain(NIGHT_SENSES, new WanderBrain(RANDOM, NEVER));
    private final MonsterBrain stalkerBrain = new StalkerBrain(LIGHT_EDGE_TILES, NIGHT_SENSES.giveUpTiles(),
            RANDOM, new WanderBrain(RANDOM, NEVER));
    private boolean gotUp;

    public Zombie(Surroundings game) {
        super(game, new HunterBrain(SENSES, new WanderBrain(RANDOM, NEVER)));
        name = GameText.ZOMBIE;
        defaultSpeed = SPEED;
        speed = defaultSpeed;
        life().resetTo(MAX_LIFE);
        attack = ATTACK;
        defense = DEFENSE;
        exp = EXP_REWARD;
        solidArea = SOLID_AREA;
        useWalkSprites(SPRITES);
    }

    /** @return true while it hunts in the dark: the player has no light, it is fast and sees far */
    public boolean huntsInTheDark() {
        return game.isDarkHere() && !game.isFlashlightOn();
    }

    /** @return true while it walks round the player's light, waiting to rush in */
    public boolean stalksTheLight() {
        return game.isFlashlightOn();
    }

    // By day it shambles; at night it is stronger, and hunts fast in the dark or stalks the light
    @Override
    public void setAction() {
        boolean night = game.isDarkHere();
        attack = night ? NIGHT_ATTACK : ATTACK;
        defense = night ? NIGHT_DEFENSE : DEFENSE;
        if (huntsInTheDark()) {
            behave(nightBrain, NIGHT_SPEED);
        } else if (stalksTheLight()) {
            behave(stalkerBrain, STALK_SPEED);
        } else {
            behave(dayBrain, SPEED);
        }
        super.setAction();
    }

    private void behave(MonsterBrain wanted, int wantedSpeed) {
        defaultSpeed = wantedSpeed;
        speed = defaultSpeed;
        if (brain() != wanted) {
            useBrain(wanted);
        }
    }

    // The only ones out at night
    @Override
    public boolean comesOutAtNight() {
        return true;
    }

    /** @return true once it has fallen and got back up (the next fall is the last) */
    public boolean hasGotUp() {
        return gotUp;
    }

    @Override
    public void updateDying() {
        super.updateDying();
        if (!alive && !gotUp) {
            getUp();
        }
    }

    // Back on its feet with half its life, as angry as before
    private void getUp() {
        gotUp = true;
        alive = true;
        dying = false;
        dyingCounter = 0;
        life().restore(MAX_LIFE / 2);
        brain().hurt(this);
        events().playSound(SoundId.RECEIVE_DAMAGE);
        events().showMessage(GameText.ZOMBIE_GETS_UP);
    }

    // Each bite that gets through makes the player bleed
    @Override
    public void landedHitOn(Player player) {
        events().playSound(SoundId.BITE);
        bleed(player, BIG_BLOOD);
        bleed(player, SMALL_BLOOD);
    }

    private void bleed(Player player, ParticleStyle blood) {
        Entity drops = new Entity(game) {
            @Override
            public ParticleStyle getParticleStyle() {
                return blood;
            }
        };
        generateParticle(drops, player);
    }

    @Override
    public void dropLoot() {
        int roll = RANDOM.nextInt(ROLL_SIDES);
        if (roll < BANKNOTE_BELOW) {
            dropMoney(new Banknote(events()), 1 + RANDOM.nextInt(MOST_BILLS));
        } else if (roll < MEDKIT_BELOW) {
            dropItem(new Medkit(events()));
        }
    }

    @Override
    protected List<String> battleCries() {
        return GameText.ZOMBIE_LINES;
    }
}
