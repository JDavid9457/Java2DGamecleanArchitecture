package domain.usecase.world;

/**
 * One tile of one map.
 *
 * @param map 0..World.MAX_MAPS-1
 * @param col column, &gt;= 0
 * @param row row, &gt;= 0
 * @throws IllegalArgumentException if a value is negative
 */
public record TileSpot(int map, int col, int row) {

    public TileSpot {
        if (map < 0 || col < 0 || row < 0) {
            throw new IllegalArgumentException("Invalid tile: map " + map + " (" + col + ", " + row + ")");
        }
    }
}
