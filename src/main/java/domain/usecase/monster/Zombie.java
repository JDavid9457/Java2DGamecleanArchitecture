package domain.usecase.monster;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import domain.model.character.Body;
import domain.model.character.BodyPart;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.usecase.entity.Entity;
import domain.usecase.entity.HitZone;
import domain.usecase.entity.Impact;
import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.Player;
import domain.usecase.entity.SeveredPart;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Banknote;
import domain.usecase.item.Medkit;
import domain.usecase.text.GameText;

/**
 * Slow and tough: it smells the player from afar and never stops coming, and
 * when it reaches them it bites, and blood flies. In the dark, if the player
 * has no flashlight lit, it sees much farther and runs as fast as they do. The first time it falls it
 * gets back up with half its life; only the second time is it gone for good.
 * Bullets and blades tear parts off it: without arms it hardly bites, without
 * legs it crawls and without its head it never gets up again.
 */
public class Zombie extends Monster {

    private static final String SPRITES = "monster/zombie";
    // Without some of its parts: monster/zombie/no_left_arm_legs_down_1...
    private static final String MAIMED_SPRITES = "monster/zombie/no_";
    private static final Map<BodyPart, Sprite> FALLEN = Map.of(
            BodyPart.HEAD, Sprite.tile("monster/zombie/part_head"),
            BodyPart.LEFT_ARM, Sprite.tile("monster/zombie/part_arm"),
            BodyPart.RIGHT_ARM, Sprite.tile("monster/zombie/part_arm"),
            BodyPart.LEGS, Sprite.tile("monster/zombie/part_legs"));
    private static final int SPEED = 1;
    private static final int MAX_LIFE = 12;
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
    // What each part takes before it comes off, in attack power of the hits that reach it
    private static final Map<BodyPart, Integer> TOUGHNESS = Map.of(BodyPart.HEAD, 7, BodyPart.LEFT_ARM, 5,
            BodyPart.RIGHT_ARM, 5, BodyPart.LEGS, 5);
    private static final int ARMLESS_ATTACK = 1;
    // Crawling it moves one frame out of two
    private static final int CRAWL_SPEED = 1;
    private static final int CRAWL_RHYTHM = 2;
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
    private final Body body = new Body(TOUGHNESS);
    private int crawlFrames;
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
        attack = biteOf(night ? NIGHT_ATTACK : ATTACK);
        defense = night ? NIGHT_DEFENSE : DEFENSE;
        if (huntsInTheDark()) {
            behave(nightBrain, NIGHT_SPEED);
        } else if (stalksTheLight()) {
            behave(stalkerBrain, STALK_SPEED);
        } else {
            behave(dayBrain, SPEED);
        }
        super.setAction();
        if (isCrawling()) {
            crawl();
        }
    }

    // It holds its prey with its arms: each one it loses makes the bite weaker
    private int biteOf(int wholeBite) {
        return switch (body.arms()) {
            case 2 -> wholeBite;
            case 1 -> Math.ceilDiv(wholeBite, 2);
            default -> ARMLESS_ATTACK;
        };
    }

    // Dragging itself, as slow by night as by day
    private void crawl() {
        defaultSpeed = CRAWL_SPEED;
        speed = CRAWL_SPEED;
        crawlFrames++;
        if (crawlFrames % CRAWL_RHYTHM == 0) {
            holdStill();
        }
    }

    /** @return true if it has lost its legs and drags itself along the ground */
    public boolean isCrawling() {
        return !body.has(BodyPart.LEGS);
    }

    /** @return true if it still has that part of its body */
    public boolean has(BodyPart part) {
        return body.has(part);
    }

    // A bullet or a blade wears out the part it reaches, until it comes off
    @Override
    public void struck(Impact impact, int strength) {
        if (!impact.severs()) {
            return;
        }
        BodyPart part = standingInFor(HitZone.reachedBy(impact, this));
        if (body.hit(part, strength)) {
            lose(part, impact.way());
        }
    }

    // Where one arm is missing, the hit goes on and reaches the other
    private BodyPart standingInFor(BodyPart part) {
        if (part == BodyPart.LEFT_ARM && !body.has(part)) {
            return BodyPart.RIGHT_ARM;
        }
        if (part == BodyPart.RIGHT_ARM && !body.has(part)) {
            return BodyPart.LEFT_ARM;
        }
        return part;
    }

    // It flies off the way the hit was going
    private void lose(BodyPart part, Direction way) {
        events().playSound(SoundId.BITE);
        bleed(this, BIG_BLOOD);
        bleed(this, SMALL_BLOOD);
        events().showMessage(GameText.ZOMBIE_LOSES.get(part));
        useWalkSprites(MAIMED_SPRITES + body.lost().stream().map(gone -> gone.name().toLowerCase(Locale.ROOT))
                .collect(Collectors.joining("_")));
        game.world().particles.add(new SeveredPart(game, this, FALLEN.get(part), way));
        if (part == BodyPart.HEAD) {
            life().drain(life().current());
        }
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
        if (!alive && !gotUp && body.has(BodyPart.HEAD)) {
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

    private void bleed(Entity wounded, ParticleStyle blood) {
        Entity drops = new Entity(game) {
            @Override
            public ParticleStyle getParticleStyle() {
                return blood;
            }
        };
        generateParticle(drops, wounded);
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
