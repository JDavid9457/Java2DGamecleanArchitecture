package domain.model.pathfinding;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * A grid of tiles to walk on. Each tile is only looked at when a search gets
 * to it: on a big map, most of them never are.
 *
 * @param columns how many, &gt;= 1
 * @param rows    how many, &gt;= 1
 * @param blocked true for the tiles nobody can walk on; only asked for tiles of the grid, not null
 */
public record Ground(int columns, int rows, Predicate<GridPoint> blocked) {

    /** Checks the sizes. */
    public Ground {
        Objects.requireNonNull(blocked, "blocked");
        if (columns < 1 || rows < 1) {
            throw new IllegalArgumentException("the ground must be at least 1x1 but was " + columns + "x" + rows);
        }
    }

    /**
     * @param solid blocked tiles, indexed as [col][row]; not null, at least 1x1, all rows the same length
     * @return that ground
     */
    public static Ground of(boolean[][] solid) {
        return new Ground(solid.length, solid[0].length, tile -> solid[tile.col()][tile.row()]);
    }

    /** @return true if that tile is part of the grid */
    public boolean contains(int col, int row) {
        return col >= 0 && row >= 0 && col < columns && row < rows;
    }

    /** @return true if it can be walked on; false outside the grid */
    public boolean isFree(int col, int row) {
        return contains(col, row) && !blocked.test(new GridPoint(col, row));
    }
}
