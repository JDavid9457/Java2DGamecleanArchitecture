package domain.model.map;

import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import domain.model.pathfinding.GridPoint;
import domain.model.text.GameText;

/**
 * The parts the world is divided into, each with its limits. Where two of
 * them overlap, the first one of the list counts. What is in none of them is
 * open country.
 */
public enum Region {

    TOWN(GameText.REGION_TOWN, 33, 60, 46, 77),
    HOSPITAL(GameText.REGION_HOSPITAL, 28, 37, 43, 47),
    VILLAGE(GameText.REGION_VILLAGE, 45, 40, 66, 58),
    CRASH_CLEARING(GameText.REGION_CLEARING, 52, 24, 64, 33),
    RUINS(GameText.REGION_RUINS, 10, 9, 23, 21),
    /** The army base, and the way into it from the desert. */
    ARMY_BASE(GameText.REGION_BASE, 71, 71, 90, 90),
    DESERT(GameText.REGION_DESERT, 67, 34, 92, 70),
    /** The slimes live here, inside its fence, and nowhere else. */
    SLIME_WOODS(GameText.REGION_SLIME_WOODS, 105, 8, 149, 57),
    QUARRY(GameText.REGION_QUARRY, 108, 62, 149, 92),
    /** Robots were made here; now they come out by themselves. */
    FACTORY(GameText.REGION_FACTORY, 108, 107, 148, 132),
    FARMLAND(GameText.REGION_FARMLAND, 10, 104, 66, 132),
    SWAMP(GameText.REGION_SWAMP, 70, 104, 104, 132),
    LAKE(GameText.REGION_LAKE, 9, 50, 32, 74),
    SOUTH_CLEARING(GameText.REGION_SOUTH_CLEARING, 41, 81, 60, 94),
    NORTH_WOODS(GameText.REGION_NORTH_WOODS, 5, 5, 98, 38);

    private final GameText title;
    private final int left;
    private final int top;
    private final int right;
    private final int bottom;

    Region(GameText title, int left, int top, int right, int bottom) {
        this.title = title;
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
    }

    /**
     * @param tile a tile of the world, not null
     * @return the part of the world it is in; empty in the open country
     */
    public static Optional<Region> at(GridPoint tile) {
        Objects.requireNonNull(tile, "tile");
        return Stream.of(values()).filter(region -> region.contains(tile)).findFirst();
    }

    /**
     * @param tile a tile of the world, not null
     * @return true if it is within its limits
     */
    public boolean contains(GridPoint tile) {
        return tilesTo(tile) == 0;
    }

    /**
     * @param tile a tile of the world, not null
     * @return how far from its limits it is, in tiles; 0 inside
     */
    public int tilesTo(GridPoint tile) {
        int across = Math.max(left - tile.col(), tile.col() - right);
        int down = Math.max(top - tile.row(), tile.row() - bottom);
        return Math.max(0, Math.max(across, down));
    }

    /** @return its name, never null */
    public GameText title() {
        return title;
    }
}
