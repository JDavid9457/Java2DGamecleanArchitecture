package domain.usecase.entity;

import java.util.List;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.model.pathfinding.GridPoint;

/** Follows the shortest way to a tile: each time, turns its walker towards the next tile of the path. */
class PathWalkerUseCase {

    private final EntityUseCase walker;
    private final Surroundings game;

    /**
     * @param walker who follows the path, not null
     * @param game   the place where it walks
     */
    PathWalkerUseCase(EntityUseCase walker, Surroundings game) {
        this.walker = walker;
        this.game = game;
    }

    /**
     * Turns the walker towards the next tile of the shortest path to (goalCol, goalRow), if there is one.
     *
     * @return true if there is a path
     */
    boolean turnTowards(int goalCol, int goalRow) {
        int tile = game.dimensions().tileSize();
        Box box = walker.solidBoxInWorld();
        List<GridPoint> path = game.pathFinder().findPath(new GridPoint(box.x() / tile, box.y() / tile),
                new GridPoint(goalCol, goalRow), walker.tilesItAvoids());

        if (!path.isEmpty()) {
            GridPoint next = path.get(0);
            enter(next.col() * tile, next.row() * tile);
        }
        return !path.isEmpty();
    }

    // Chooses the direction that moves the walker's solid area into the tile at (nextX, nextY)
    private void enter(int nextX, int nextY) {
        Box box = walker.solidBoxInWorld();
        int tile = game.dimensions().tileSize();
        boolean insideColumn = box.x() >= nextX && box.right() < nextX + tile;
        boolean insideRow = box.y() >= nextY && box.bottom() < nextY + tile;

        if (insideColumn && box.y() != nextY) {
            walker.face(box.y() > nextY ? Direction.UP : Direction.DOWN);
        } else if (insideRow) {
            turnHorizontally(box.x(), nextX);
        } else if (box.y() != nextY && box.x() != nextX) {
            turnDiagonally(box.y() > nextY, box.x() > nextX);
        }
    }

    private void turnHorizontally(int left, int nextX) {
        if (left > nextX) {
            walker.face(Direction.LEFT);
        } else if (left < nextX) {
            walker.face(Direction.RIGHT);
        }
    }

    // The next tile is diagonal: try the vertical move first, else go sideways
    private void turnDiagonally(boolean goalIsAbove, boolean goalIsLeft) {
        walker.face(goalIsAbove ? Direction.UP : Direction.DOWN);
        walker.checkCollision();
        if (walker.isBlocked()) {
            walker.face(goalIsLeft ? Direction.LEFT : Direction.RIGHT);
        }
    }
}
