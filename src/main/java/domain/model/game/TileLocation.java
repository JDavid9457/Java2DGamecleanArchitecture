package domain.model.game;

/**
 * One tile of one map.
 *
 * @param map map index, &gt;= 0
 * @param col column, &gt;= 0
 * @param row row, &gt;= 0
 */
public record TileLocation(int map, int col, int row) {

    /** @throws IllegalArgumentException if a value is negative */
    public TileLocation {
        if (map < 0 || col < 0 || row < 0) {
            throw new IllegalArgumentException("Negative tile location: " + map + "/" + col + "/" + row);
        }
    }
}
