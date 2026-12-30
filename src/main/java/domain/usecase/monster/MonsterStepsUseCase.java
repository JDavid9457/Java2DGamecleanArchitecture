package domain.usecase.monster;

import java.util.Objects;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.EntityUseCase;

/** Where a monster puts its feet: after somebody, to a place, or away from the player. */
public class MonsterStepsUseCase {

    // Looking for a path is costly: it is done again only every few frames, or when it bumps into something
    private static final int PATH_REFRESH_FRAMES = 15;
    // Closer than this it just walks straight at them
    private static final double STRAIGHT_AT_TILES = 1.5;

    private final MonsterUseCase monsterUseCase;
    private final Surroundings game;
    private final MonsterSensesUseCase senses;
    private int framesToNextPath;
    private boolean wayFound = true;

    /**
     * @param monsterUseCase who walks, not null
     * @param game           the place, not null
     */
    MonsterStepsUseCase(MonsterUseCase monsterUseCase, Surroundings game) {
        this.monsterUseCase = Objects.requireNonNull(monsterUseCase, "monster");
        this.game = Objects.requireNonNull(game, "game");
        this.senses = monsterUseCase.senses();
    }

    /**
     * Walks towards someone along the shortest way around walls, or straight
     * at them when they are very close.
     *
     * @param target not null
     */
    public void chase(EntityUseCase target) {
        if (senses.tilesTo(target) <= STRAIGHT_AT_TILES) {
            monsterUseCase.face(openWay(steadyWay(senses.dxTo(target), senses.dyTo(target)), senses.dxTo(target),
                    senses.dyTo(target)));
            return;
        }
        if (framesToNextPath > 0 && !monsterUseCase.isBlocked()) {
            framesToNextPath--;
            return;
        }
        Box goal = target.solidBoxInWorld();
        int tile = game.dimensions().tileSize();
        monsterUseCase.searchPath(MonsterSensesUseCase.centerX(goal) / tile, MonsterSensesUseCase.centerY(goal) / tile);
        framesToNextPath = framesToTheNextTile();
    }

    // Going diagonally, the longer side changes at every step: it keeps its way while it is still a good one
    private Direction steadyWay(int dx, int dy) {
        int ahead = dx * monsterUseCase.direction().dx() + dy * monsterUseCase.direction().dy();
        boolean stillGood = ahead * 2 > Math.max(Math.abs(dx), Math.abs(dy));
        return stillGood ? monsterUseCase.direction() : Direction.toward(dx, dy);
    }

    // With a wall in the way, it goes round it by the other side of the corner
    private Direction openWay(Direction way, int dx, int dy) {
        boolean sideways = way.dx() != 0;
        Direction other = sideways ? Direction.toward(0, dy) : Direction.toward(dx, 0);
        boolean leadsThere = sideways ? dy != 0 : dx != 0;
        boolean isShut = game.collisionChecker().isWallAhead(monsterUseCase, way, monsterUseCase.speed());
        return isShut && leadsThere
                && !game.collisionChecker().isWallAhead(monsterUseCase, other, monsterUseCase.speed()) ? other : way;
    }

    // It looks at its way again as soon as it fits in the next row or column. After a fixed time, a
    // fast one could go past it, come back just as far, and never leave.
    private int framesToTheNextTile() {
        int tile = game.dimensions().tileSize();
        Box me = monsterUseCase.solidBoxInWorld();
        int pace = Math.max(1, monsterUseCase.speed());
        int into = Math.floorMod(monsterUseCase.direction().dx() == 0 ? me.y() : me.x(), tile);
        boolean backwards = monsterUseCase.direction() == Direction.UP || monsterUseCase.direction() == Direction.LEFT;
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
        Box me = monsterUseCase.solidBoxInWorld();
        if (MonsterSensesUseCase.centerX(me) / tile == place.col()
                && MonsterSensesUseCase.centerY(me) / tile == place.row()) {
            monsterUseCase.holdStill();
            return;
        }
        if (framesToNextPath > 0 && !monsterUseCase.isBlocked()) {
            framesToNextPath--;
        } else {
            wayFound = monsterUseCase.searchPath(place.col(), place.row()) || stepInto(place);
            framesToNextPath = framesToTheNextTile();
        }
        if (!wayFound) {
            monsterUseCase.holdStill();
        }
    }

    // Its corner is already on that tile: there is no path left, only the last step to its middle
    private boolean stepInto(GridPoint place) {
        int tile = game.dimensions().tileSize();
        Box me = monsterUseCase.solidBoxInWorld();
        boolean onItsEdge = me.x() / tile == place.col() && me.y() / tile == place.row();
        if (onItsEdge) {
            monsterUseCase.face(Direction.toward(place.col() * tile + tile / 2 - MonsterSensesUseCase.centerX(me),
                    place.row() * tile + tile / 2 - MonsterSensesUseCase.centerY(me)));
        }
        return onItsEdge;
    }

    /**
     * Runs from the player: straight away from them, or to one side if a wall
     * is in the way.
     */
    public void fleeFromPlayer() {
        Direction away = steadyWay(-senses.playerDx(), -senses.playerDy());
        boolean vertical = away == Direction.UP || away == Direction.DOWN;
        Direction[] tries = vertical
                ? new Direction[] { away, Direction.LEFT, Direction.RIGHT }
                : new Direction[] { away, Direction.UP, Direction.DOWN };
        for (Direction way : tries) {
            monsterUseCase.face(way);
            monsterUseCase.checkCollision();
            if (!monsterUseCase.isBlocked()) {
                return;
            }
        }
        monsterUseCase.face(away);
    }

    /** The player is in its way: it goes to one side of them, the one it already took if it is still open. */
    public void sidestepPlayer() {
        boolean vertical = Math.abs(senses.playerDy()) > Math.abs(senses.playerDx());
        Direction one = vertical ? Direction.RIGHT : Direction.DOWN;
        Direction kept = monsterUseCase.direction() == one.opposite() ? monsterUseCase.direction() : one;
        boolean isShut = game.collisionChecker().isWallAhead(monsterUseCase, kept, monsterUseCase.speed());
        monsterUseCase.face(isShut ? kept.opposite() : kept);
    }

    /** Goes after the player to stay by their side, without getting in their way. */
    public void accompanyPlayer(double tiles) {
        if (senses.tilesToPlayer() > tiles) {
            chase(game.player());
        } else {
            monsterUseCase.holdStill();
        }
    }
}
