package domain.usecase.world;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.GameMap;
import domain.model.geometry.Box;
import domain.model.pathfinding.GridPoint;

/**
 * One or several places where no monster nor machine goes in, nor even comes near:
 * they keep a few tiles away from their limits. Only the robots that obey the player
 * may go in with them. Whoever is inside is safe.
 * The buildings inside are part of them.
 */
public final class RefugeUseCase {

    /** How many tiles away from the railings they stay. */
    public static final int MARGIN = 2;

    /** The town in the meadow southwest of the village, by the lake. */
    public static final RefugeUseCase TOWN = new RefugeUseCase(List.of(new Fence(33, 60, 46, 77)),
            Set.of(GameMap.LABORATORY.ordinal(), GameMap.TOWN_FARM.ordinal(), GameMap.TOWN_COTTAGE.ordinal(),
                    GameMap.RESTAURANT.ordinal()));

    /**
     * The clearing where the plane fell, with Don Rogelio's house: whoever wakes up there has nothing to fight with.
     */
    public static final RefugeUseCase CLEARING = new RefugeUseCase(List.of(new Fence(53, 26, 63, 32)),
            Set.of(GameMap.ROGELIO_REFUGE.ordinal()));

    /** All of them: what monsters and machines stay out of. */
    public static final RefugeUseCase ANY = TOWN.and(CLEARING);

    private static final int WORLD = GameMap.WORLD.ordinal();

    // The limits themselves (the railings, where there are), corners included
    private record Fence(int left, int top, int right, int bottom) {
    }

    private final List<Fence> fences;
    private final Set<Integer> buildings;

    private RefugeUseCase(List<Fence> fences, Set<Integer> buildings) {
        this.fences = fences;
        this.buildings = buildings;
    }

    private RefugeUseCase and(RefugeUseCase other) {
        return new RefugeUseCase(Stream.concat(fences.stream(), other.fences.stream()).toList(),
                Stream.concat(buildings.stream(), other.buildings.stream()).collect(Collectors.toUnmodifiableSet()));
    }

    /**
     * @param map  map index
     * @param tile a tile of it, not null
     * @return true if it is inside: within the railings, or in one of its buildings
     */
    public boolean shelters(int map, GridPoint tile) {
        return depth(map, tile) > MARGIN;
    }

    /**
     * @param game the game, not null
     * @return true if the player is inside: nobody hunts them there
     */
    public boolean sheltersPlayer(Surroundings game) {
        Box box = game.player().solidBoxInWorld();
        return shelters(game.world().currentMap(), tileAt(game.dimensions().tileSize(),
                box.x() + box.width() / 2, box.y() + box.height() / 2));
    }

    /**
     * @param tileSize pixels of a tile, &gt;= 1
     * @param x        world pixels
     * @param y        world pixels
     * @return the tile of that point; beyond the first column or row, where nothing is, the nearest one
     */
    public static GridPoint tileAt(int tileSize, int x, int y) {
        return new GridPoint(Math.max(0, Math.floorDiv(x, tileSize)), Math.max(0, Math.floorDiv(y, tileSize)));
    }

    /**
     * @param map  map index
     * @param tile a tile of it, not null
     * @return true if monsters and machines stay out of it: it is inside, or too close to the railings
     */
    public boolean keepsAway(int map, GridPoint tile) {
        return depth(map, tile) > 0;
    }

    /**
     * Someone who should not be there can always walk out, but never further in.
     *
     * @param map  map index
     * @param from where they are, not null
     * @param to   where they want to go, not null
     * @return true if that would take them nearer to its middle
     */
    public boolean isFurtherIn(int map, GridPoint from, GridPoint to) {
        return depth(map, to) > depth(map, from);
    }

    // Tiles inside its margin: 0 out of it, 1 on its edge...
    private int depth(int map, GridPoint tile) {
        Objects.requireNonNull(tile, "tile");
        if (buildings.contains(map)) {
            return Integer.MAX_VALUE;
        }
        if (map != WORLD) {
            return 0;
        }
        int deepest = 0;
        for (Fence fence : fences) {
            deepest = Math.max(deepest, depth(fence, tile));
        }
        return deepest;
    }

    private static int depth(Fence fence, GridPoint tile) {
        int across = Math.min(tile.col() - fence.left(), fence.right() - tile.col());
        int down = Math.min(tile.row() - fence.top(), fence.bottom() - tile.row());
        return Math.max(0, Math.min(across, down) + MARGIN + 1);
    }
}
