package domain.usecase.world;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.pathfinding.FloodSearch;
import domain.model.pathfinding.GridPoint;
import domain.model.pathfinding.PathSearch;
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
     * @param start where the entity is, inside the map, not null
     * @param goal  where it wants to go, inside the map, not null
     * @return the tiles to walk through, ending at goal; empty if there is no path
     */
    public List<GridPoint> findPath(GridPoint start, GridPoint goal) {
        lastPath = search.findPath(blockedTiles(), start, goal);
        return lastPath;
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
     * @return the tiles to go through, without the first one; empty if there is no such tile that can be reached,
     *         or it is there already
     */
    public List<GridPoint> wayToNearest(GridPoint start, Predicate<GridPoint> goal) {
        return new FloodSearch(blockedTiles()).wayToNearest(start, goal);
    }

    private boolean[][] blockedTiles() {
        GridSize size = tileMap.size(world.currentMap());
        int columns = size.columns();
        int rows = size.rows();
        boolean[][] solid = new boolean[columns][rows];
        for (int col = 0; col < columns; col++) {
            for (int row = 0; row < rows; row++) {
                solid[col][row] = tileMap.isSolid(world.currentMap(), col, row);
            }
        }
        for (InteractiveTile tile : world.interactiveTilesHere()) {
            if (tile != null && tile.isDestructible()) {
                solid[tile.worldX() / dimensions.tileSize()][tile.worldY() / dimensions.tileSize()] = true;
            }
        }
        return solid;
    }
}
