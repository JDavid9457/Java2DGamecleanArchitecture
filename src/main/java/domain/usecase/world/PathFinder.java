package domain.usecase.world;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Stream;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Box;
import domain.model.pathfinding.FloodSearch;
import domain.model.pathfinding.GridPoint;
import domain.model.pathfinding.PathSearch;
import domain.usecase.entity.Entity;
import domain.usecase.map.TileMap;
import domain.usecase.pathfinding.AStarPathSearch;
import domain.usecase.tile.InteractiveTile;

/**
 * Finds paths on the current map. Builds the grid of blocked tiles (solid
 * tiles and trees that can be cut) and hands it to a PathSearch.
 */
public class PathFinder {

    private static final int MAX_STEPS = 500;

    private final GameDimensions dimensions;
    private final TileMap tileMap;
    private final World world;
    private final PathSearch search = new AStarPathSearch(MAX_STEPS);
    private List<GridPoint> lastPath = List.of();

    /**
     * @throws NullPointerException if an argument is null
     */
    public PathFinder(GameDimensions dimensions, TileMap tileMap, World world) {
        this.dimensions = Objects.requireNonNull(dimensions, "dimensions");
        this.tileMap = Objects.requireNonNull(tileMap, "tileMap");
        this.world = Objects.requireNonNull(world, "world");
    }

    /**
     * @param start where the entity is, not null
     * @param goal  where it wants to go, not null
     * @return the tiles to walk through, ending at goal; empty if there is no path, or if one of them is outside
     *         the map
     */
    public List<GridPoint> findPath(GridPoint start, GridPoint goal) {
        return findPath(start, goal, tile -> false);
    }

    /**
     * The same, for someone who does not walk through some tiles although they could.
     *
     * @param avoided true for those tiles, not null
     * @return the way without them; empty if there is none, or the goal is one of them
     */
    public List<GridPoint> findPath(GridPoint start, GridPoint goal, Predicate<GridPoint> avoided) {
        if (!isInside(start) || !isInside(goal) || avoided.test(goal)) {
            return List.of();
        }
        boolean[][] blocked = blockedTiles(avoided);
        // Who stands against a vehicle may share a tile with it: they are still looked for
        blocked[goal.col()][goal.row()] = tileMap.isSolid(world.currentMap(), goal.col(), goal.row());
        lastPath = search.findPath(blocked, start, goal);
        return lastPath;
    }

    private boolean isInside(GridPoint place) {
        return tileMap.contains(world.currentMap(), place.col(), place.row());
    }

    /** @return the last path found (drawn on screen as a debug aid) */
    public List<GridPoint> getLastPath() {
        return lastPath;
    }

    /**
     * The way to the nearest tile of a kind, however far it is.
     *
     * @param start where from, not null
     * @param goal  true for the tiles that are looked for, not null
     * @param avoided true for the tiles that are not walked through although they could be, not null
     * @return the tiles to go through, without the first one; empty if there is no such tile that can be reached,
     *         or it is there already
     */
    public List<GridPoint> wayToNearest(GridPoint start, Predicate<GridPoint> goal, Predicate<GridPoint> avoided) {
        return new FloodSearch(blockedTiles(avoided)).wayToNearest(start, goal);
    }

    private boolean[][] blockedTiles(Predicate<GridPoint> avoided) {
        GridSize size = tileMap.size(world.currentMap());
        int columns = size.columns();
        int rows = size.rows();
        boolean[][] solid = new boolean[columns][rows];
        for (int col = 0; col < columns; col++) {
            for (int row = 0; row < rows; row++) {
                solid[col][row] = tileMap.isSolid(world.currentMap(), col, row)
                        || avoided.test(new GridPoint(col, row));
            }
        }
        for (InteractiveTile tile : world.interactiveTilesHere()) {
            if (tile != null && tile.isDestructible()) {
                solid[tile.worldX() / dimensions.tileSize()][tile.worldY() / dimensions.tileSize()] = true;
            }
        }
        blockWhatStandsThere(solid);
        return solid;
    }

    // Things that cannot be walked through (a computer, a vehicle) and people, who are gone round
    private void blockWhatStandsThere(boolean[][] solid) {
        Stream.of(world.objectsHere()).filter(item -> item != null && item.isSolid())
                .forEach(item -> blockItsTile(solid, item.solidBoxInWorld()));
        for (Entity npc : world.npcsHere()) {
            if (npc != null && npc.isObstacle()) {
                block(solid, npc.solidBoxInWorld());
            } else if (npc != null) {
                blockItsTile(solid, npc.solidBoxInWorld());
            }
        }
    }

    // Only the tile its middle is on: it may be leaving the others
    private void blockItsTile(boolean[][] solid, Box box) {
        int middleX = box.x() + box.width() / 2;
        int middleY = box.y() + box.height() / 2;
        block(solid, new Box(middleX, middleY, 1, 1));
    }

    private void block(boolean[][] solid, Box box) {
        int tile = dimensions.tileSize();
        for (int col = Math.max(0, box.x() / tile); col <= Math.min(solid.length - 1, box.right() / tile); col++) {
            for (int row = Math.max(0, box.y() / tile); row <= Math.min(solid[0].length - 1, box.bottom() / tile); row++) {
                solid[col][row] = true;
            }
        }
    }
}
