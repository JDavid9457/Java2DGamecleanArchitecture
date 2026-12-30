package domain.usecase.monster;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

import domain.contracts.MonsterBrain;
import domain.contracts.Surroundings;
import domain.model.character.Edge;
import domain.model.entity.ParticleStyle;
import domain.model.game.GameMap;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.hack.HackOrder;
import domain.model.hack.HackTechnique;
import domain.model.hack.Hackable;
import domain.model.monster.RobotBuild;
import domain.model.pathfinding.GridPoint;
import domain.model.text.GameText;
import domain.usecase.entity.Impact;
import domain.usecase.entity.Smoke;
import domain.usecase.entity.SpriteSet;
import domain.usecase.item.AmmoBox;
import domain.usecase.item.Battery;
import domain.usecase.item.BluePotion;
import domain.usecase.item.Item;
import domain.usecase.item.ItemBag;
import domain.usecase.item.ManaCrystal;
import domain.usecase.item.MoneyCard;
import domain.usecase.item.RedPotion;
import domain.usecase.item.TruckPart;
import domain.usecase.projectile.Laser;
import domain.usecase.tile.InteractiveTile;
import domain.usecase.tile.OreVein;
import domain.usecase.vehicle.Truck;

/**
 * A guard of metal: it shoots its laser at a player lined up with it and is
 * hard to hurt. Being metal, a bottle does not make it dizzy (a stone still
 * knocks it out). It is all of one piece: hits only make sparks fly, and badly
 * damaged it gives off smoke. Broken, it shuts down and collapses; only too
 * much energy (the laser gun, another explosion) makes it blow up.
 * It only looks ahead: from behind, a phone can get into it while it has not
 * noticed the player; from then on it is theirs, until it breaks.
 */
public class Robot extends Monster implements Hackable {

    private static final int STEPS = 8;
    // After the name of the pictures of its model: about to blow up, on the player's side, on the ground
    private static final String LIT = "_lit";
    private static final String ALLY = "_ally";
    private static final String FALLEN = "_fallen";
    private static final ParticleStyle SPARKS = new ParticleStyle(0xFFD24A, 5, 2, 18);
    // With this part of its life or less, in percent, it smokes: a puff every so many frames
    private static final int BADLY_DAMAGED = 50;
    private static final int SMOKE_EVERY = 18;
    private static final Box SOLID_AREA = new Box(10, 16, 28, 30);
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

    // As an ally it goes faster than the player walks when it has been left behind
    private static final int CATCH_UP_SPEED = 5;
    private static final double LEFT_BEHIND_TILES = 4.5;
    // Its laser goes at full power: two shots for a soldier or a bandit, three for another robot
    private static final int ALLY_LASER = 5;
    // Told to blow up: with nobody to run at, three seconds counting the beeps; if not, as long as it may take
    private static final int OVERLOAD_FRAMES = 3 * 60 - ExplodingDeath.FUSE_FRAMES;
    private static final int RUN_FRAMES = 8 * 60;
    // Already next to its target, it goes off almost at once
    private static final int SHORT_FUSE = 24;

    private final RobotKind kind;
    private final HunterBrain ownBrain;
    private boolean overloaded;
    private int framesToSmoke;
    private boolean controlled;
    private int fuse = ExplodingDeath.FUSE_FRAMES;
    private int overloadFrames;
    // What it carries for the player (a part of the truck, a mineral), or null
    private Item load;

    public Robot(Surroundings game) {
        this(game, RobotKind.GUARD);
    }

    /**
     * @param game the place, not null
     * @param kind its model, not null
     */
    protected Robot(Surroundings game, RobotKind kind) {
        this(game, kind, new HunterBrain(kind.senses(), new WanderBrain(RANDOM, LASER_ONE_IN), Eyes.FORWARD));
    }

    private Robot(Surroundings game, RobotKind kind, HunterBrain brain) {
        super(game, brain);
        this.kind = kind;
        ownBrain = brain;
        name = kind.title();
        exp = kind.exp();
        projectile = new Laser(game);
        solidArea = SOLID_AREA;
        fitWith(kind.foe());
        look().useFigureSprites(kind.sprites(), STEPS);
    }

    private void fitWith(RobotBuild build) {
        walkAt(build.speed());
        life().resetTo(build.life());
        attack = build.attack();
        defense = build.armour();
    }

    /** @return its model, never null */
    public final RobotKind kind() {
        return kind;
    }

    // Metal does not get dizzy: it only makes fun of the bottle
    @Override
    public void makeDizzy(int frames) {
        speech().say(GameText.ROBOT_NOT_DIZZY.text());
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

    // How it looks now: on the player's side only its lights change, from red to green
    private void dress() {
        look().useFigureSprites(sprites(), STEPS);
    }

    private String sprites() {
        return isOnPlayersSide() ? kind.sprites() + ALLY : kind.sprites();
    }

    @Override
    public void startDying() {
        useDeath(overloaded ? new ExplodingDeath(walkSprites(), SpriteSet.striding(kind.sprites() + LIT, STEPS), fuse)
                : new ShutDownDeath(Sprite.tile(sprites() + FALLEN)));
        putDown();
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
    public Optional<HackTechnique> weakSpot() {
        return kind.weakSpot();
    }

    /** Another robot has seen the player: it goes after them too, if nobody has hacked it. */
    final void hearAlarm() {
        if (canBeHacked()) {
            ownBrain.hurt(this);
        }
    }

    @Override
    public void connect() {
        useBrain(Monster::holdStill);
        speech().say(GameText.ROBOT_CONNECTED.text());
    }

    @Override
    public void disconnect(boolean alarmed) {
        useBrain(ownBrain);
        if (alarmed) {
            stun(0);
            ownBrain.hurt(this);
            speech().say(GameText.ROBOT_INTRUDER.text());
        }
    }

    @Override
    public void takeOver() {
        controlled = true;
        projectile = new Laser(game, ALLY_LASER, Edge.CUTTING);
        fitWith(kind.friend());
        useBrain(new GuardBrain());
        dress();
        speech().say(GameText.ROBOT_ALLY.text());
    }

    @Override
    public boolean isUnderControl() {
        return isOnPlayersSide() && alive && !dying;
    }

    // Unless it was sent to guard a place or to explore
    @Override
    public boolean followsPlayer() {
        return isUnderControl() && !(brain() instanceof PostBrain) && !(brain() instanceof ExploreBrain)
                && !(brain() instanceof FetchBrain) && !(brain() instanceof MineBrain);
    }

    // Any new order stops the countdown of the one to blow up
    @Override
    public void obey(HackOrder order) {
        overloadFrames = 0;
        putDown();
        switch (order) {
            case PROTECT -> follow(new GuardBrain(), GameText.ROBOT_PROTECTS.text());
            case ATTACK -> follow(new AttackBrain(), GameText.ROBOT_ATTACKS.text());
            case GO_TO -> goTo(senses().ownTile());
            case EXPLORE -> follow(new ExploreBrain(() -> comeBack(GameText.ROBOT_EXPLORED.text()),
                    () -> comeBack(GameText.ROBOT_TIRED.text())), GameText.ROBOT_EXPLORES.text());
            case REPAIR -> follow(new RepairBrain(this::finishRepair), GameText.ROBOT_REPAIRING.text());
            case WORK -> work();
            case SHUT_DOWN -> breakDown(false);
            case BLOW_UP -> runAndBlowUp();
        }
    }

    @Override
    public void setAction() {
        if (followsPlayer()) {
            walkAt(senses().tilesToPlayer() > LEFT_BEHIND_TILES ? CATCH_UP_SPEED : kind.friend().speed());
        }
        super.setAction();
    }

    /** @return the pace of its model now, in pixels each frame */
    final int ownPace() {
        return (isOnPlayersSide() ? kind.friend() : kind.foe()).speed();
    }

    @Override
    public OptionalDouble repairProgress() {
        return brain() instanceof RepairBrain
                ? OptionalDouble.of((double) life().current() / life().max()) : OptionalDouble.empty();
    }

    @Override
    public boolean isDamaged() {
        return life().current() < life().max();
    }

    private void work() {
        if (game.world().currentMap() == GameMap.GOLD_MINE.ordinal()) {
            follow(new MineBrain(this, () -> comeBack(GameText.ROBOT_MINED.text()),
                    () -> comeBack(GameText.ROBOT_TIRED.text())), GameText.ROBOT_MINES.text());
        } else {
            follow(new FetchBrain(this, () -> comeBack(GameText.ROBOT_FETCHED.text()),
                    () -> comeBack(GameText.ROBOT_TIRED.text())), GameText.ROBOT_FETCHES.text());
        }
    }

    private void comeBack(String answer) {
        putDown();
        follow(new GuardBrain(), answer);
    }

    @Override
    public Optional<Item> carried() {
        return Optional.ofNullable(load);
    }

    // Takes a part of the truck from the floor
    void pickUp(TruckPart part) {
        Item[] floor = game.world().objectsHere();
        for (int i = 0; i < floor.length; i++) {
            if (floor[i] == part) {
                floor[i] = null;
                load = part;
                events().playSound(SoundId.COIN);
                speech().say(GameText.ROBOT_FOUND.formatted(part.name()));
                return;
            }
        }
    }

    // Fits on the truck the part it carries
    void handOver(Truck truck) {
        if (load instanceof TruckPart part) {
            load = null;
            truck.fit(part.part());
        }
    }

    /** @return how many blows at a vein each of its own is worth, &gt;= 1 */
    protected int workPower() {
        return 1;
    }

    // One blow at a vein of the mine: when it breaks, what was in it goes to its arms
    void hit(OreVein vein) {
        vein.playSe();
        generateParticle(vein, vein);
        vein.life().drain(workPower());
        if (vein.life().isEmpty()) {
            InteractiveTile[] tiles = game.world().interactiveTilesHere();
            tiles[Arrays.asList(tiles).indexOf(vein)] = vein.getDestroyedForm();
            load = vein.mineral();
            speech().say(GameText.ROBOT_FOUND.formatted(load.name()));
        }
    }

    // What it carries goes to the player's bag, or to the floor if it is full
    void giveToPlayer() {
        if (ItemBag.hasRoomFor(game.player().inventory(), load)) {
            ItemBag.store(game.player().inventory(), load);
            events().playSound(SoundId.COIN);
            events().showMessage(GameText.ROBOT_GIVES.formatted(load.name()));
            load = null;
        } else {
            putDown();
        }
    }

    // What it carries is left on the floor
    private void putDown() {
        if (load != null) {
            dropItem(load);
            load = null;
        }
    }

    private void finishRepair() {
        events().playSound(SoundId.POWER_UP);
        follow(new GuardBrain(), GameText.ROBOT_REPAIRED.text());
    }

    @Override
    public void goTo(GridPoint place) {
        overloadFrames = 0;
        follow(new PostBrain(place), GameText.ROBOT_GOES.text());
    }

    private void follow(MonsterBrain orders, String answer) {
        useBrain(orders);
        speech().say(answer);
    }

    private void runAndBlowUp() {
        boolean someoneToRunAt = senses().nearestEnemyOfThePlayer(BomberBrain.SIGHT_TILES).isPresent();
        overloadFrames = someoneToRunAt ? RUN_FRAMES : OVERLOAD_FRAMES;
        follow(new BomberBrain(this::goOff), someoneToRunAt ? GameText.ROBOT_BOMB.text() : GameText.ROBOT_OVERLOAD.text());
    }

    private void goOff() {
        overloadFrames = 0;
        fuse = SHORT_FUSE;
        breakDown(true);
    }

    final void walkAt(int pace) {
        defaultSpeed = pace;
        speed = pace;
    }

    @Override
    public boolean isOnPlayersSide() {
        return controlled;
    }

    /** Once it obeys the player it goes with them everywhere, also into the fenced town. */
    @Override
    public boolean staysOutOfRefuges() {
        return !isOnPlayersSide();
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
    }

    // If it did not blow up, its battery can still be used
    @Override
    public void dropLoot() {
        dropFrom(loot());
        if (!overloaded) {
            dropItem(new Battery(events()));
        }
    }

    /** @return what it may carry, never null */
    protected LootTable loot() {
        return LOOT;
    }

    @Override
    protected List<String> battleCries() {
        return GameText.ROBOT_LINES.lines();
    }
}
