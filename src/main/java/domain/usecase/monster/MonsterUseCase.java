package domain.usecase.monster;

import java.util.List;
import java.util.Objects;

import domain.model.entity.EntityType;
import domain.model.entity.ParticleStyle;
import domain.model.geometry.Direction;
import domain.model.geometry.Velocity;
import domain.model.text.GameText;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.ParticleUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.entity.SpriteSetUseCase;
import domain.usecase.entity.gateway.Surroundings;
import domain.usecase.item.CashUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.monster.gateway.DeathStyle;
import domain.usecase.monster.gateway.MonsterBrain;
import domain.usecase.world.RefugeUseCase;

/**
 * Base of every monster. What it does is decided by its {@link MonsterBrain};
 * this class offers the actions a brain can use (wander, shoot, wait), with its
 * {@link MonsterStepsUseCase} to walk and its {@link MonsterSensesUseCase} to look around.
 */
public abstract class MonsterUseCase extends EntityUseCase {

    // While after the player, a line about every 2 seconds at most (and only after some quiet)
    private static final int SHOUT_ONE_IN = 120;
    // A laser does not fly much farther
    private static final double LASER_TILES = 8;

    private MonsterBrain brain;
    private final MonsterSensesUseCase senses;
    private final MonsterStepsUseCase steps;
    private final ToughnessUseCase toughness = new ToughnessUseCase(this);
    private DeathStyle death = new BlinkDeathUseCase();

    /** @throws NullPointerException if brain is null */
    protected MonsterUseCase(Surroundings game, MonsterBrain brain) {
        super(game);
        type = EntityType.MONSTER;
        this.brain = Objects.requireNonNull(brain, "brain");
        this.senses = new MonsterSensesUseCase(this, game);
        this.steps = new MonsterStepsUseCase(this, game);
    }

    /** @return what it notices around it, never null */
    public MonsterSensesUseCase senses() {
        return senses;
    }

    /** @return its ways of walking, never null */
    public MonsterStepsUseCase steps() {
        return steps;
    }

    /** @return how it decides what to do */
    public MonsterBrain brain() {
        return brain;
    }

    /**
     * Gives it another way of deciding what to do.
     *
     * @throws NullPointerException if brain is null
     */
    public void useBrain(MonsterBrain brain) {
        this.brain = Objects.requireNonNull(brain, "brain");
    }

    /**
     * Gives it its own way of dying; without this it just blinks.
     *
     * @throws NullPointerException if style is null
     */
    protected void useDeath(DeathStyle style) {
        death = Objects.requireNonNull(style, "style");
    }

    @Override
    public void updateDying() {
        dyingCounter++;
        if (death.advance(this, dyingCounter)) {
            alive = false;
        }
    }

    @Override
    public boolean isUnseen() {
        return dying && death.hides(dyingCounter);
    }

    // ------------------------------------------------------------------
    // What a way of dying can do with it
    // ------------------------------------------------------------------

    /** Changes how it looks. */
    void lookLike(SpriteSetUseCase pictures) {
        look().useWalkSprites(pictures);
    }

    /** @return the place where it is */
    Surroundings surroundings() {
        return game;
    }

    /** Pieces of that kind fly out of it in all eight directions. */
    void burst(ParticleStyle pieces) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) {
                    game.world().particles.add(new ParticleUseCase(game, this, pieces, new Velocity(dx, dy)));
                }
            }
        }
    }

    /** One frame; before anything, it is as hard as the level of the player asks for. */
    @Override
    public void update() {
        PlayerUseCase player = game.player();
        toughness.keepUp(player.growth().difficulty(), player.growth().level());
        super.update();
    }

    /** It has been given another life (a robot that changes sides): it grows from that one. */
    protected final void isAnotherNow() {
        toughness.forget();
    }

    @Override
    public void setAction() {
        if (isPlayerSheltered() && isHostile() && senses.prey() == game.player()) {
            lowerWeapon();
            wander();
            return;
        }
        brain.think(this);
    }

    @Override
    public void hearShot(int tiles) {
        if (isHostile() && !isDying() && senses.tilesToPlayer() <= tiles) {
            brain.hear(this);
        }
    }

    /** Monsters and machines. */
    @Override
    public boolean staysOutOfRefuges() {
        return true;
    }

    /** @return true if the player is in a refuge: there is no getting to them */
    public boolean isPlayerSheltered() {
        return RefugeUseCase.ANY.sheltersPlayer(game);
    }

    @Override
    public void damageReaction() {
        brain.hurt(this);
    }

    // ------------------------------------------------------------------
    // Actions a brain can use
    // ------------------------------------------------------------------

    /** Walks in a random direction, changing it every two seconds. */
    public void wander() {
        wanderRandomly();
    }

    /** Keeps going the way the player's hit pushed it (the way the player faces), for a while. */
    public void runWithThePush() {
        face(game.player().direction());
        keepGoing();
    }

    /**
     * Walks towards the player along the shortest way around walls, or
     * straight at them when they are very close.
     */
    public void chasePlayer() {
        shout();
        steps.chase(game.player());
    }

    /** The same, but after its prey: the player or a robot on their side. */
    public void chasePrey() {
        shout();
        steps.chase(senses.prey());
    }

    /** Stays where it is this frame (it may still turn). */
    public void holdStill() {
        standStill = true;
    }

    /**
     * It has its prey in its sight: it faces them and shoots. By default it
     * throws its projectile, if it has one ready.
     */
    public void aimAtPrey() {
        shout();
        facePrey();
        shoot();
    }

    /** Its prey is out of sight: a gun goes back. By default nothing happens. */
    public void lowerWeapon() {
        // Nothing to put away
    }

    /** Turns to face its prey. */
    public void facePrey() {
        faceTowards(senses.prey());
    }

    /** Turns to face someone, not null. */
    public void faceTowards(EntityUseCase target) {
        face(Direction.toward(senses.dxTo(target), senses.dyTo(target)));
    }

    /**
     * Throws its projectile where it faces, if it has one and it is ready
     * (the last one has landed and the cool-down is over).
     *
     * @return true if it threw it
     */
    public boolean shoot() {
        boolean ready = canShoot();
        if (ready) {
            fireProjectile();
        }
        return ready;
    }

    /** @return true if it has something to throw and can still do it, ready or not */
    public boolean isArmed() {
        return projectile != null;
    }

    /** @return how far what it throws gets, in tiles, &gt; 0 */
    public double reachTiles() {
        return LASER_TILES;
    }

    /** @return true if it has a projectile ready: the last one has landed and the cool-down is over */
    public boolean canShoot() {
        return projectile != null && !projectile.isAlive() && isShotReady();
    }

    // ------------------------------------------------------------------
    // What a brain can sense
    // ------------------------------------------------------------------

    /**
     * Leaves money where it stands.
     *
     * @param cashUseCase what is dropped, not null
     * @param units       how many of its unit it stands for, &gt;= 1
     */
    protected void dropMoney(CashUseCase cashUseCase, int units) {
        cashUseCase.setAmount(units);
        dropItem(cashUseCase);
    }

    /**
     * Leaves one or two things from its table where it stands, and the jackpot if it comes up.
     *
     * @param table what it may carry, not null
     */
    protected void dropFrom(LootTableUseCase table) {
        for (ItemUseCase itemUseCase : table.roll(events(), RANDOM)) {
            dropItem(itemUseCase);
        }
    }

    /** @return what it shouts while after the player; by default nothing */
    protected List<String> battleCries() {
        return List.of();
    }

    // After the player it shouts now and then (never more than one line every few seconds)
    private void shout() {
        if (RANDOM.nextInt(SHOUT_ONE_IN) == 0) {
            speech().remark(battleCries(), RANDOM);
        }
    }

    // A stone knocks it out: it complains
    @Override
    public void stun(int frames) {
        super.stun(frames);
        complain(GameText.STUNNED_LINES.lines());
    }

    // A bottle makes it dizzy: half asleep
    @Override
    public void makeDizzy(int frames) {
        super.makeDizzy(frames);
        complain(GameText.DIZZY_LINES.lines());
    }

    /** Says one of these when it is knocked out or dizzy; those who cannot talk make their own noise. */
    protected void complain(List<String> lines) {
        speech().say(GameText.pick(lines, RANDOM));
    }

    /** @return true if it carries something it stole from the player (a thief then runs away) */
    public boolean carriesLoot() {
        return false;
    }

    /** @return true if its life is at or below that part of the maximum, from 0 to 100 */
    public boolean lifeAtOrBelow(int percent) {
        return life().current() * 100 <= life().max() * percent;
    }

}
