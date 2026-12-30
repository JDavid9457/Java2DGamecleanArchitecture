package domain.usecase.monster;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.model.geometry.Velocity;
import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.Entity;
import domain.usecase.entity.EntityType;
import domain.usecase.entity.Particle;
import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.SpriteSet;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Cash;
import domain.usecase.item.Item;
import domain.usecase.object.WorldObject;
import domain.usecase.text.GameText;
import domain.usecase.world.Refuge;

/**
 * Base of every monster. What it does is decided by its {@link MonsterBrain};
 * this class only offers the actions a brain can use (wander, chase, flee,
 * shoot) and what it can sense (where the player is, how hurt it is).
 */
public abstract class Monster extends Entity {

    // Looking for a path is costly: it is done again only every few frames, or when it bumps into something
    private static final int PATH_REFRESH_FRAMES = 15;
    // While after the player, a line about every 2 seconds at most (and only after some quiet)
    private static final int SHOUT_ONE_IN = 120;
    // Closer than this it just walks straight at the player
    private static final double STRAIGHT_AT_TILES = 1.5;

    // A laser does not fly much farther
    private static final double LASER_TILES = 8;

    private MonsterBrain brain;
    private int framesToNextPath;
    private boolean wayFound = true;
    private DeathStyle death = new BlinkDeath();

    /** @throws NullPointerException if brain is null */
    protected Monster(Surroundings game, MonsterBrain brain) {
        super(game);
        type = EntityType.MONSTER;
        this.brain = Objects.requireNonNull(brain, "brain");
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
    void lookLike(SpriteSet pictures) {
        useWalkSprites(pictures);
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
                    game.world().particles.add(new Particle(game, this, pieces, new Velocity(dx, dy)));
                }
            }
        }
    }

    @Override
    public void setAction() {
        if (isPlayerSheltered() && isHostile() && prey() == game.player()) {
            lowerWeapon();
            wander();
            return;
        }
        brain.think(this);
    }

    @Override
    public void hearShot(int tiles) {
        if (isHostile() && !isDying() && tilesToPlayer() <= tiles) {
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
        return Refuge.ANY.sheltersPlayer(game);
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
        chase(game.player());
    }

    /** The same, but after its prey: the player or a robot on their side. */
    public void chasePrey() {
        shout();
        chase(prey());
    }

    /**
     * Walks towards someone along the shortest way around walls, or straight
     * at them when they are very close.
     *
     * @param target not null
     */
    public void chase(Entity target) {
        if (tilesTo(target) <= STRAIGHT_AT_TILES) {
            face(openWay(steadyWay(dxTo(target), dyTo(target)), dxTo(target), dyTo(target)));
            return;
        }
        if (framesToNextPath > 0 && !collisionOn) {
            framesToNextPath--;
            return;
        }
        Box goal = target.solidBoxInWorld();
        int tile = game.dimensions().tileSize();
        searchPath(centerX(goal) / tile, centerY(goal) / tile);
        framesToNextPath = framesToTheNextTile();
    }

    // Going diagonally, the longer side changes at every step: it keeps its way while it is still a good one
    private Direction steadyWay(int dx, int dy) {
        int ahead = dx * direction.dx() + dy * direction.dy();
        boolean stillGood = ahead * 2 > Math.max(Math.abs(dx), Math.abs(dy));
        return stillGood ? direction : Direction.toward(dx, dy);
    }

    // With a wall in the way, it goes round it by the other side of the corner
    private Direction openWay(Direction way, int dx, int dy) {
        boolean sideways = way.dx() != 0;
        Direction other = sideways ? Direction.toward(0, dy) : Direction.toward(dx, 0);
        boolean leadsThere = sideways ? dy != 0 : dx != 0;
        boolean isShut = game.collisionChecker().isWallAhead(this, way, speed);
        return isShut && leadsThere && !game.collisionChecker().isWallAhead(this, other, speed) ? other : way;
    }

    // It looks at its way again as soon as it fits in the next row or column. After a fixed time, a
    // fast one could go past it, come back just as far, and never leave.
    private int framesToTheNextTile() {
        int tile = game.dimensions().tileSize();
        Box me = solidBoxInWorld();
        int pace = Math.max(1, speed);
        int into = Math.floorMod(direction.dx() == 0 ? me.y() : me.x(), tile);
        boolean backwards = direction == Direction.UP || direction == Direction.LEFT;
        int left = backwards ? into / pace : (tile - into + pace - 1) / pace;
        return left == 0 ? PATH_REFRESH_FRAMES : Math.min(PATH_REFRESH_FRAMES, left);
    }

    /**
     * Walks to a tile along the shortest way, and stays there. If there is no
     * way to it, it does not move.
     *
     * @param place tile of its map, not null
     */
    public void walkTo(GridPoint place) {
        int tile = game.dimensions().tileSize();
        Box me = solidBoxInWorld();
        if (centerX(me) / tile == place.col() && centerY(me) / tile == place.row()) {
            holdStill();
            return;
        }
        if (framesToNextPath > 0 && !collisionOn) {
            framesToNextPath--;
        } else {
            wayFound = searchPath(place.col(), place.row()) || stepInto(place);
            framesToNextPath = framesToTheNextTile();
        }
        if (!wayFound) {
            holdStill();
        }
    }

    // Its corner is already on that tile: there is no path left, only the last step to its middle
    private boolean stepInto(GridPoint place) {
        int tile = game.dimensions().tileSize();
        Box me = solidBoxInWorld();
        boolean onItsEdge = me.x() / tile == place.col() && me.y() / tile == place.row();
        if (onItsEdge) {
            face(Direction.toward(place.col() * tile + tile / 2 - centerX(me), place.row() * tile + tile / 2 - centerY(me)));
        }
        return onItsEdge;
    }

    /**
     * Runs from the player: straight away from them, or to one side if a wall
     * is in the way.
     */
    public void fleeFromPlayer() {
        Direction away = steadyWay(-playerDx(), -playerDy());
        boolean vertical = away == Direction.UP || away == Direction.DOWN;
        Direction[] tries = vertical
                ? new Direction[] { away, Direction.LEFT, Direction.RIGHT }
                : new Direction[] { away, Direction.UP, Direction.DOWN };
        for (Direction way : tries) {
            face(way);
            checkCollision();
            if (!collisionOn) {
                return;
            }
        }
        face(away);
    }

    /** The player is in its way: it goes to one side of them, the one it already took if it is still open. */
    public void sidestepPlayer() {
        boolean vertical = Math.abs(playerDy()) > Math.abs(playerDx());
        Direction one = vertical ? Direction.RIGHT : Direction.DOWN;
        Direction kept = direction == one.opposite() ? direction : one;
        boolean isShut = game.collisionChecker().isWallAhead(this, kept, speed);
        face(isShut ? kept.opposite() : kept);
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
        faceTowards(prey());
    }

    /** Turns to face someone, not null. */
    public void faceTowards(Entity target) {
        face(Direction.toward(dxTo(target), dyTo(target)));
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
     * @param cash  what is dropped, not null
     * @param units how many of its unit it stands for, &gt;= 1
     */
    protected void dropMoney(Cash cash, int units) {
        cash.setAmount(units);
        dropItem(cash);
    }

    /**
     * Leaves one or two things from its table where it stands, and the jackpot if it comes up.
     *
     * @param table what it may carry, not null
     */
    protected void dropFrom(LootTable table) {
        for (Item item : table.roll(events(), RANDOM)) {
            dropItem(item);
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

    /** @return horizontal distance from its center to the player's, in pixels (negative: the player is left) */
    public int playerDx() {
        return dxTo(game.player());
    }

    private int dxTo(WorldObject target) {
        return centerX(target.solidBoxInWorld()) - centerX(solidBoxInWorld());
    }

    /** @return vertical distance from its center to the player's, in pixels (negative: the player is above) */
    public int playerDy() {
        return dyTo(game.player());
    }

    private int dyTo(WorldObject target) {
        return centerY(target.solidBoxInWorld()) - centerY(solidBoxInWorld());
    }

    /**
     * @return true if its prey is in its row or its column (within half a tile) with no solid
     *         tile in between: a straight throw would reach them
     */
    public boolean preyInClearLine() {
        return inClearLine(prey());
    }

    /**
     * @param target not null
     * @return true if a straight throw would reach them: in its row or its column, with no wall in between
     */
    public boolean inClearLine(Entity target) {
        int half = game.dimensions().tileSize() / 2;
        boolean inLine = Math.abs(dxTo(target)) <= half || Math.abs(dyTo(target)) <= half;
        return inLine && noWallBetween(target);
    }

    // Walks tile by tile from its center to the target's, looking for a solid tile
    private boolean noWallBetween(Entity target) {
        int tile = game.dimensions().tileSize();
        Box me = solidBoxInWorld();
        int col = centerX(me) / tile;
        int row = centerY(me) / tile;
        Box goal = target.solidBoxInWorld();
        int goalCol = centerX(goal) / tile;
        int goalRow = centerY(goal) / tile;
        while (col != goalCol || row != goalRow) {
            col += Integer.signum(goalCol - col);
            row += Integer.signum(goalRow - row);
            if (game.tileMap().isSolid(game.world().currentMap(), col, row)) {
                return false;
            }
        }
        return true;
    }

    /**
     * @param tiles how far it can see, &gt; 0
     * @return true if its prey is in front of it (the way it faces), lined up with it, that close
     *         and with no wall between
     */
    public boolean seesPrey(double tiles) {
        Entity prey = prey();
        boolean ahead = direction == Direction.toward(dxTo(prey), dyTo(prey));
        return ahead && tilesTo(prey) <= tiles && inClearLine(prey);
    }

    /** @return true if its prey is somewhere ahead of it (not beside nor behind) with no wall in between */
    public boolean preyInFront() {
        Entity prey = prey();
        int ahead = dxTo(prey) * direction.dx() + dyTo(prey) * direction.dy();
        int aside = Math.abs(dxTo(prey) * direction.dy()) + Math.abs(dyTo(prey) * direction.dx());
        return ahead > 0 && aside <= ahead && noWallBetween(prey);
    }

    /** @return the tile it stands on */
    public GridPoint ownTile() {
        return tileOf(this);
    }

    /** @return the tile someone or something is on */
    public GridPoint tileOf(WorldObject who) {
        Box box = who.solidBoxInWorld();
        int tile = game.dimensions().tileSize();
        return new GridPoint(centerX(box) / tile, centerY(box) / tile);
    }

    /** @return who it hunts: the player, or a robot on their side that is closer to it (if it attacks machines) */
    public Entity prey() {
        Entity player = game.player();
        if (!attacksMachines()) {
            return player;
        }
        double toPlayer = tilesTo(player);
        return Arrays.stream(game.world().monstersHere())
                .filter(other -> other != null && other != this && other.isOnPlayersSide() && !other.isDying())
                .filter(other -> tilesTo(other) < toPlayer)
                .min(Comparator.comparingDouble(this::tilesTo)).orElse(player);
    }

    /**
     * @return how easy its prey is to notice: 1, or less if it is the player with silent boots. How far a
     *         monster that looks and listens notices them is multiplied by it
     */
    public double preyNoticeability() {
        return prey() == game.player() ? game.player().noticeability() : 1;
    }

    /** @return straight-line distance to its prey, in tiles */
    public double tilesToPrey() {
        return tilesTo(prey());
    }

    /** @return straight-line distance to the player, in tiles */
    public double tilesToPlayer() {
        return tilesTo(game.player());
    }

    /** @return straight-line distance to someone or something, in tiles */
    public double tilesTo(WorldObject target) {
        return Math.hypot(dxTo(target), dyTo(target)) / game.dimensions().tileSize();
    }

    /**
     * @param tiles how far it looks, &gt; 0
     * @return the nearest monster of its map that is the player's enemy, if there is one that close
     */
    public Optional<Entity> nearestEnemyOfThePlayer(double tiles) {
        return Arrays.stream(game.world().monstersHere())
                .filter(other -> other != null && other != this && other.isHostile() && !other.isDying())
                .filter(other -> tilesTo(other) <= tiles)
                .min(Comparator.comparingDouble(this::tilesTo));
    }

    /** Goes after the player to stay by their side, without getting in their way. */
    public void accompanyPlayer(double tiles) {
        if (tilesToPlayer() > tiles) {
            chase(game.player());
        } else {
            holdStill();
        }
    }

    private static int centerX(Box box) {
        return box.x() + box.width() / 2;
    }

    private static int centerY(Box box) {
        return box.y() + box.height() / 2;
    }
}
