package domain.usecase.monster;

import java.util.List;

import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.hack.HackOrder;
import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.Impact;
import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.Smoke;
import domain.usecase.entity.SpriteSet;
import domain.usecase.entity.Surroundings;
import domain.usecase.hack.Hackable;
import domain.usecase.item.AmmoBox;
import domain.usecase.item.Battery;
import domain.usecase.item.BluePotion;
import domain.usecase.item.ManaCrystal;
import domain.usecase.item.MoneyCard;
import domain.usecase.item.RedPotion;
import domain.usecase.projectile.Laser;
import domain.usecase.text.GameText;

/**
 * A guard of metal: it shoots its laser at a player lined up with it and is
 * hard to hurt. Being metal, a bottle does not make it dizzy (a stone still
 * knocks it out). It is all of one piece: hits only make sparks fly, and badly
 * damaged it gives off smoke. Broken, it shuts down and collapses; only too
 * much energy (the laser gun, another explosion) makes it blow up.
 * It only looks ahead: from behind, a phone can get into it while it has not
 * noticed the player.
 */
public class Robot extends Monster implements Hackable {

    private static final String SPRITES = "monster/robot";
    private static final String LIT_SPRITES = "monster/robot_lit";
    private static final ParticleStyle SPARKS = new ParticleStyle(0xFFD24A, 5, 2, 18);
    private static final Sprite FALLEN = Sprite.tile("monster/robot_fallen");
    private static final Sprite ALLY_FALLEN = Sprite.tile("monster/robot_ally_fallen");
    // With this part of its life or less, in percent, it smokes: a puff every so many frames
    private static final int BADLY_DAMAGED = 50;
    private static final int SMOKE_EVERY = 18;
    private static final int SPEED = 2;
    private static final int MAX_LIFE = 8;
    private static final int ATTACK = 2;
    private static final int DEFENSE = 2;
    private static final int EXP_REWARD = 6;
    private static final Box SOLID_AREA = new Box(10, 16, 28, 30);
    // It sees the player 6 tiles ahead of it, gives up at 10 and aims its laser up to 7 tiles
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

    private static final String ALLY_SPRITES = "monster/robot_ally";
    // As an ally it hurries to keep up with the player
    private static final int ALLY_SPEED = 3;
    // and it is repaired and holds out twice as long
    private static final int ALLY_LIFE = 2 * MAX_LIFE;
    /** Frames it does what the phone says before it starts again as an enemy. */
    public static final int CONTROL_FRAMES = 90 * 60;
    private static final int WARNING_FRAMES = 10 * 60;
    // Told to blow up: with nobody to run at, three seconds counting the beeps; if not, as long as it may take
    private static final int OVERLOAD_FRAMES = 3 * 60 - ExplodingDeath.FUSE_FRAMES;
    private static final int RUN_FRAMES = 8 * 60;
    // Already next to its target, it goes off almost at once
    private static final int SHORT_FUSE = 24;

    private final HunterBrain ownBrain;
    private boolean overloaded;
    private int framesToSmoke;
    private int controlFrames;
    private int fuse = ExplodingDeath.FUSE_FRAMES;
    private int overloadFrames;

    public Robot(Surroundings game) {
        this(game, new HunterBrain(SENSES, new WanderBrain(RANDOM, LASER_ONE_IN), Eyes.FORWARD));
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
    }

    // Metal does not get dizzy: it only makes fun of the bottle
    @Override
    public void makeDizzy(int frames) {
        speech().say(GameText.ROBOT_NOT_DIZZY);
    }

    // ------------------------------------------------------------------
    // Damage, and how it ends
    // ------------------------------------------------------------------

    @Override
    public void struck(Impact impact, int strength) {
        overloaded = impact.edge().overloadsMachines();
        if (overloaded) {
            // Its armour does not help it: as much again as the hit itself
            life().drain(strength);
        } else {
            burst(SPARKS);
        }
    }

    // How it looks now: blue if it is on the player's side
    private void dress() {
        useWalkSprites(isOnPlayersSide() ? ALLY_SPRITES : SPRITES);
    }

    @Override
    public void startDying() {
        useDeath(overloaded ? new ExplodingDeath(walkSprites(), SpriteSet.walking(LIT_SPRITES), fuse)
                : new ShutDownDeath(isOnPlayersSide() ? ALLY_FALLEN : FALLEN));
        super.startDying();
    }

    private void smokeIfBadlyDamaged() {
        framesToSmoke--;
        if (framesToSmoke <= 0 && lifeAtOrBelow(BADLY_DAMAGED)) {
            framesToSmoke = SMOKE_EVERY;
            game.world().particles.add(new Smoke(game, this));
        }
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
    public void takeOver() {
        controlFrames = CONTROL_FRAMES;
        life().resetTo(ALLY_LIFE);
        useBrain(new GuardBrain());
        walkAt(ALLY_SPEED);
        speech().say(GameText.ROBOT_ALLY);
    }

    @Override
    public boolean isUnderControl() {
        return isOnPlayersSide() && alive && !dying;
    }

    // Any new order stops the countdown of the one to blow up
    @Override
    public void obey(HackOrder order) {
        overloadFrames = 0;
        switch (order) {
            case PROTECT -> follow(new GuardBrain(), GameText.ROBOT_PROTECTS);
            case ATTACK -> follow(new AttackBrain(), GameText.ROBOT_ATTACKS);
            case GO_TO -> goTo(ownTile());
            case REPAIR -> follow(new RepairBrain(this::finishRepair), GameText.ROBOT_REPAIRING);
            case SHUT_DOWN -> breakDown(false);
            case BLOW_UP -> runAndBlowUp();
        }
    }

    @Override
    public boolean isDamaged() {
        return life().current() < life().max();
    }

    private void finishRepair() {
        events().playSound(SoundId.POWER_UP);
        follow(new GuardBrain(), GameText.ROBOT_REPAIRED);
    }

    @Override
    public void goTo(GridPoint place) {
        overloadFrames = 0;
        follow(new PostBrain(place), GameText.ROBOT_GOES);
    }

    private void follow(MonsterBrain orders, String answer) {
        useBrain(orders);
        speech().say(answer);
    }

    private GridPoint ownTile() {
        Box me = solidBoxInWorld();
        int tile = game.dimensions().tileSize();
        return new GridPoint((me.x() + me.width() / 2) / tile, (me.y() + me.height() / 2) / tile);
    }

    private void runAndBlowUp() {
        boolean someoneToRunAt = nearestEnemyOfThePlayer(BomberBrain.SIGHT_TILES).isPresent();
        overloadFrames = someoneToRunAt ? RUN_FRAMES : OVERLOAD_FRAMES;
        follow(new BomberBrain(this::goOff), someoneToRunAt ? GameText.ROBOT_BOMB : GameText.ROBOT_OVERLOAD);
    }

    private void goOff() {
        overloadFrames = 0;
        fuse = SHORT_FUSE;
        breakDown(true);
    }

    // Its own program starts again
    private void reboot() {
        useBrain(ownBrain);
        int lost = Math.max(0, MAX_LIFE - life().current());
        life().resetTo(MAX_LIFE);
        life().drain(lost);
        walkAt(SPEED);
        speech().say(GameText.ROBOT_REBOOTED);
    }

    private void walkAt(int pace) {
        dress();
        defaultSpeed = pace;
        speed = pace;
    }

    @Override
    public boolean isOnPlayersSide() {
        return controlFrames > 0;
    }

    // Under control it stays with the player also at night
    @Override
    public boolean comesOutAtNight() {
        return !thinksForItself();
    }

    private void breakDown(boolean blowingUp) {
        overloaded = blowingUp;
        life().drain(life().current());
        game.player().combat().defeat(this);
    }

    @Override
    public void update() {
        super.update();
        smokeIfBadlyDamaged();
        if (overloadFrames > 0 && --overloadFrames == 0) {
            breakDown(true);
        }
        if (controlFrames > 0 && overloadFrames == 0) {
            loseControl();
        }
    }

    private void loseControl() {
        controlFrames--;
        if (controlFrames == WARNING_FRAMES) {
            speech().say(GameText.ROBOT_LAST_SECONDS);
        } else if (controlFrames == 0) {
            reboot();
        }
    }

    // If it did not blow up, its battery can still be used
    @Override
    public void dropLoot() {
        dropFrom(LOOT);
        if (!overloaded) {
            dropItem(new Battery(events()));
        }
    }

    @Override
    protected List<String> battleCries() {
        return GameText.ROBOT_LINES;
    }
}
