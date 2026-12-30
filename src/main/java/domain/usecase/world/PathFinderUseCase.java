package domain.usecase.world;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Box;
import domain.model.pathfinding.FloodSearch;
import domain.model.pathfinding.GridPoint;
import domain.model.pathfinding.Ground;
import domain.model.pathfinding.gateway.PathSearch;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.map.TileMapUseCase;
import domain.usecase.pathfinding.AStarPathSearchUseCase;
import domain.usecase.tile.InteractiveTileUseCase;

/**
 * Finds paths on the current map. Builds the grid of blocked tiles (solid
 * tiles and trees that can be cut) and hands it to a PathSearch.
 */
public class PathFinderUseCase {

    private static final int MAX_STEPS = 500;

    private final GameDimensions dimensions;
    private final TileMapUseCase tileMapUseCase;
    private final WorldUseCase worldUseCase;
    private final PathSearch search = new AStarPathSearchUseCase(MAX_STEPS);
    private List<GridPoint> lastPath = List.of();

    /**
     * @throws NullPointerException if an argument is null
     */
    public PathFinderUseCase(GameDimensions dimensions, TileMapUseCase tileMapUseCase, WorldUseCase worldUseCase) {
        this.dimensions = Objects.requireNonNull(dimensions, "dimensions");
        this.tileMapUseCase = Objects.requireNonNull(tileMapUseCase, "tileMap");
        this.worldUseCase = Objects.requireNonNull(worldUseCase, "world");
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
        Predicate<GridPoint> blocked = blockedTiles(avoided);
        // Who stands against a vehicle may share a tile with it: they are still looked for
        lastPath = search.findPath(ground(tile -> tile.equals(goal) ? isSolid(goal) : blocked.test(tile)), start, goal);
        return lastPath;
    }

    private boolean isInside(GridPoint place) {
        return tileMapUseCase.contains(worldUseCase.currentMap(), place.col(), place.row());
    }

    /** @return the last path found (drawn on screen as a debug aid) */
    public List<GridPoint> getLastPath() {
        return lastPath;
    }

    /**
     * The way to the nearest tile of a kind, however far it is.
     *
     * @param start   where from, not null
     * @param goal    true for the tiles that are looked for, not null
     * @param avoided true for the tiles that are not walked through although they could be, not null
     * @return the tiles to go through, without the first one; empty if there is no such tile that can be reached,
     *         or it is there already
     */
    public List<GridPoint> wayToNearest(GridPoint start, Predicate<GridPoint> goal, Predicate<GridPoint> avoided) {
        return new FloodSearch(ground(blockedTiles(avoided))).wayToNearest(start, goal);
    }

    private Ground ground(Predicate<GridPoint> blocked) {
        GridSize size = tileMapUseCase.size(worldUseCase.currentMap());
        return new Ground(size.columns(), size.rows(), blocked);
    }

    private boolean isSolid(GridPoint tile) {
        return tileMapUseCase.isSolid(worldUseCase.currentMap(), tile.col(), tile.row());
    }

    // What stands somewhere is noted down now; the rest is asked tile by tile, only where the search gets to
    private Predicate<GridPoint> blockedTiles(Predicate<GridPoint> avoided) {
        Set<GridPoint> taken = new HashSet<>();
        for (InteractiveTileUseCase tile : worldUseCase.interactiveTilesHere()) {
            if (tile != null && tile.isDestructible()) {
                taken.add(new GridPoint(tile.worldX() / dimensions.tileSize(),
                        tile.worldY() / dimensions.tileSize()));
            }
        }
        blockWhatStandsThere(taken);
        return tile -> isSolid(tile) || taken.contains(tile) || avoided.test(tile);
    }

    // Things that cannot be walked through (a computer, a vehicle) and people, who are gone round
    private void blockWhatStandsThere(Set<GridPoint> taken) {
        Stream.of(worldUseCase.objectsHere()).filter(item -> item != null
                && item.isSolid()).forEach(item -> blockItsTile(taken, item.solidBoxInWorld()));
        for (EntityUseCase npc : worldUseCase.npcsHere()) {
            if (npc != null && npc.isObstacle()) {
                block(taken, npc.solidBoxInWorld());
            } else if (npc != null) {
                blockItsTile(taken, npc.solidBoxInWorld());
            }
        }
    }

    // Only the tile its middle is on: it may be leaving the others
    private void blockItsTile(Set<GridPoint> taken, Box box) {
        int middleX = box.x() + box.width() / 2;
        int middleY = box.y() + box.height() / 2;
        block(taken, new Box(middleX, middleY, 1, 1));
    }

    private void block(Set<GridPoint> taken, Box box) {
        int tile = dimensions.tileSize();
        for (int col = Math.max(0, box.x() / tile); col <= box.right() / tile; col++) {
            for (int row = Math.max(0, box.y() / tile); row <= box.bottom() / tile; row++) {
                taken.add(new GridPoint(col, row));
            }
        }
    }
}
