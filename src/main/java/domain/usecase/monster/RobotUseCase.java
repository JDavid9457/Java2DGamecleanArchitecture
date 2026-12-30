package domain.usecase.monster;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

import domain.usecase.monster.gateway.MonsterBrain;
import domain.usecase.entity.gateway.Surroundings;
import domain.model.character.Edge;
import domain.model.entity.ParticleStyle;
import domain.model.game.GameMap;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.hack.HackOrder;
import domain.model.hack.HackTechnique;
import domain.model.hack.gateway.Hackable;
import domain.model.monster.RobotBuild;
import domain.model.pathfinding.GridPoint;
import domain.model.text.GameText;
import domain.usecase.entity.ImpactUseCase;
import domain.usecase.entity.SmokeUseCase;
import domain.usecase.entity.SpriteSetUseCase;
import domain.usecase.item.AmmoBoxUseCase;
import domain.usecase.item.BatteryUseCase;
import domain.usecase.item.BluePotionUseCase;
import domain.usecase.item.ItemBagUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.ManaCrystalUseCase;
import domain.usecase.item.MoneyCardUseCase;
import domain.usecase.item.RedPotionUseCase;
import domain.usecase.item.TruckPartUseCase;
import domain.usecase.projectile.LaserUseCase;
import domain.usecase.tile.InteractiveTileUseCase;
import domain.usecase.tile.OreVeinUseCase;
import domain.usecase.vehicle.TruckUseCase;

/**
 * A guard of metal: it shoots its laser at a player lined up with it and is
 * hard to hurt. Being metal, a bottle does not make it dizzy (a stone still
 * knocks it out). It is all of one piece: hits only make sparks fly, and badly
 * damaged it gives off smoke. Broken, it shuts down and collapses; only too
 * much energy (the laser gun, another explosion) makes it blow up.
 * It only looks ahead: from behind, a phone can get into it while it has not
 * noticed the player; from then on it is theirs, until it breaks.
 */
public class RobotUseCase extends MonsterUseCase implements Hackable {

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
    private static final int NEVER = Integer.MAX_VALUE;
    // What a robot may carry: money cards ($50 to $200), potions...; one in five a card of $200 to $1000
    private static final LootTableUseCase LOOT = new LootTableUseCase()
            .add(4, LootTableUseCase.money(MoneyCardUseCase::new, 4, 1, RANDOM))
            .add(2, RedPotionUseCase::new)
            .add(2, BluePotionUseCase::new)
            .add(2, AmmoBoxUseCase::new)
            .add(1, ManaCrystalUseCase::new)
            .jackpot(5, LootTableUseCase.money(MoneyCardUseCase::new, 5, 4, RANDOM));

    // As an ally it goes faster than the player walks when it has been left behind
    private static final int CATCH_UP_SPEED = 5;
    private static final double LEFT_BEHIND_TILES = 4.5;
    // Its laser goes at full power: two shots for a soldier or a bandit, three for another robot
    private static final int ALLY_LASER = 5;
    // Told to blow up: with nobody to run at, three seconds counting the beeps; if not, as long as it may take
    private static final int OVERLOAD_FRAMES = 3 * 60 - ExplodingDeathUseCase.FUSE_FRAMES;
    private static final int RUN_FRAMES = 8 * 60;
    // Already next to its target, it goes off almost at once
    private static final int SHORT_FUSE = 24;

    private final RobotKindUseCase kind;
    private HunterBrainUseCase ownBrain;
    private boolean onPatrol;
    private boolean overloaded;
    private int framesToSmoke;
    private boolean controlled;
    private int fuse = ExplodingDeathUseCase.FUSE_FRAMES;
    private int overloadFrames;
    // What it carries for the player (a part of the truck, a mineral), or null
    private ItemUseCase load;

    public RobotUseCase(Surroundings game) {
        this(game, RobotKindUseCase.GUARD);
    }

    /**
     * @param game the place, not null
     * @param kind its model, not null
     */
    protected RobotUseCase(Surroundings game, RobotKindUseCase kind) {
        this(game, kind, new HunterBrainUseCase(kind.senses(), new WanderBrainUseCase(RANDOM, NEVER),
                EyesUseCase.FORWARD));
    }

    private RobotUseCase(Surroundings game, RobotKindUseCase kind, HunterBrainUseCase brain) {
        super(game, brain);
        this.kind = kind;
        ownBrain = brain;
        name = kind.title();
        exp = kind.exp();
        projectile = new LaserUseCase(game);
        solidArea = SOLID_AREA;
        fitWith(kind.foe());
        look().useFigureSprites(kind.sprites(), STEPS);
    }

    /** From now on, while it sees nobody, it goes up and down the roads of the world. */
    public final void patrolTheRoads() {
        ownBrain = new HunterBrainUseCase(kind.senses(), new RoadPatrolBrainUseCase(RANDOM), EyesUseCase.FORWARD);
        useBrain(ownBrain);
        onPatrol = true;
    }

    /** @return true if it goes up and down the roads: today it is here, tomorrow anywhere */
    public final boolean isOnPatrol() {
        return onPatrol;
    }

    private void fitWith(RobotBuild build) {
        walkAt(build.speed());
        life().resetTo(build.life());
        isAnotherNow();
        attack = build.attack();
        defense = build.armour();
    }

    /** @return its model, never null */
    public final RobotKindUseCase kind() {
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
    public void struck(ImpactUseCase impactUseCase, int strength) {
        overloaded = impactUseCase.edge().overloadsMachines();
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
        useDeath(overloaded ? new ExplodingDeathUseCase(walkSprites(), SpriteSetUseCase.striding(kind.sprites() + LIT,
                STEPS), fuse)
                : new ShutDownDeathUseCase(Sprite.tile(sprites() + FALLEN)));
        putDown();
        super.startDying();
    }

    private void smokeIfBadlyDamaged() {
        framesToSmoke--;
        if (framesToSmoke <= 0 && lifeAtOrBelow(BADLY_DAMAGED)) {
            framesToSmoke = SMOKE_EVERY;
            game.world().particles.add(new SmokeUseCase(game, this));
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
        useBrain(MonsterUseCase::holdStill);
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
        projectile = new LaserUseCase(game, ALLY_LASER, Edge.CUTTING);
        fitWith(kind.friend());
        useBrain(new GuardBrainUseCase());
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
        return isUnderControl() && !(brain() instanceof PostBrainUseCase) && !(brain() instanceof ExploreBrainUseCase)
                && !(brain() instanceof FetchBrainUseCase) && !(brain() instanceof MineBrainUseCase);
    }

    // Any new order stops the countdown of the one to blow up
    @Override
    public void obey(HackOrder order) {
        overloadFrames = 0;
        putDown();
        switch (order) {
            case PROTECT -> follow(new GuardBrainUseCase(), GameText.ROBOT_PROTECTS.text());
            case ATTACK -> follow(new AttackBrainUseCase(), GameText.ROBOT_ATTACKS.text());
            case GO_TO -> goTo(senses().ownTile());
            case EXPLORE -> follow(new ExploreBrainUseCase(() -> comeBack(GameText.ROBOT_EXPLORED.text()),
                    () -> comeBack(GameText.ROBOT_TIRED.text())), GameText.ROBOT_EXPLORES.text());
            case REPAIR -> follow(new RepairBrainUseCase(this::finishRepair), GameText.ROBOT_REPAIRING.text());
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
        return brain() instanceof RepairBrainUseCase
                ? OptionalDouble.of((double) life().current() / life().max()) : OptionalDouble.empty();
    }

    @Override
    public boolean isDamaged() {
        return life().current() < life().max();
    }

    private void work() {
        if (game.world().currentMap() == GameMap.GOLD_MINE.ordinal()) {
            follow(new MineBrainUseCase(this, () -> comeBack(GameText.ROBOT_MINED.text()),
                    () -> comeBack(GameText.ROBOT_TIRED.text())), GameText.ROBOT_MINES.text());
        } else {
            follow(new FetchBrainUseCase(this, () -> comeBack(GameText.ROBOT_FETCHED.text()),
                    () -> comeBack(GameText.ROBOT_TIRED.text())), GameText.ROBOT_FETCHES.text());
        }
    }

    private void comeBack(String answer) {
        putDown();
        follow(new GuardBrainUseCase(), answer);
    }

    @Override
    public Optional<ItemUseCase> carried() {
        return Optional.ofNullable(load);
    }

    // Takes a part of the truck from the floor
    void pickUp(TruckPartUseCase part) {
        ItemUseCase[] floor = game.world().objectsHere();
        for (int i = 0; i < floor.length; i++) {
            if (floor[i] == part) {
                floor[i] = null;
                load = part;
                emitSound(SoundId.COIN);
                speech().say(GameText.ROBOT_FOUND.formatted(part.name()));
                return;
            }
        }
    }

    // Fits on the truck the part it carries
    void handOver(TruckUseCase truckUseCase) {
        if (load instanceof TruckPartUseCase part) {
            load = null;
            truckUseCase.fit(part.part());
        }
    }

    /** @return how many blows at a vein each of its own is worth, &gt;= 1 */
    protected int workPower() {
        return 1;
    }

    // One blow at a vein of the mine: when it breaks, what was in it goes to its arms
    void hit(OreVeinUseCase vein) {
        vein.playSe();
        generateParticle(vein, vein);
        vein.life().drain(workPower());
        if (vein.life().isEmpty()) {
            InteractiveTileUseCase[] tiles = game.world().interactiveTilesHere();
            tiles[Arrays.asList(tiles).indexOf(vein)] = vein.getDestroyedForm();
            load = vein.mineral();
            speech().say(GameText.ROBOT_FOUND.formatted(load.name()));
        }
    }

    // What it carries goes to the player's bag, or to the floor if it is full
    void giveToPlayer() {
        if (ItemBagUseCase.hasRoomFor(game.player().inventory(), load)) {
            ItemBagUseCase.store(game.player().inventory(), load);
            emitSound(SoundId.COIN);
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
        emitSound(SoundId.POWER_UP);
        follow(new GuardBrainUseCase(), GameText.ROBOT_REPAIRED.text());
    }

    @Override
    public void goTo(GridPoint place) {
        overloadFrames = 0;
        follow(new PostBrainUseCase(place), GameText.ROBOT_GOES.text());
    }

    private void follow(MonsterBrain orders, String answer) {
        useBrain(orders);
        speech().say(answer);
    }

    private void runAndBlowUp() {
        boolean someoneToRunAt = senses().nearestEnemyOfThePlayer(BomberBrainUseCase.SIGHT_TILES).isPresent();
        overloadFrames = someoneToRunAt ? RUN_FRAMES : OVERLOAD_FRAMES;
        follow(new BomberBrainUseCase(this::goOff), someoneToRunAt ? GameText.ROBOT_BOMB.text()
                : GameText.ROBOT_OVERLOAD.text());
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
            dropItem(new BatteryUseCase(events()));
        }
    }

    /** @return what it may carry, never null */
    protected LootTableUseCase loot() {
        return LOOT;
    }

    @Override
    protected List<String> battleCries() {
        return GameText.ROBOT_LINES.lines();
    }
}
