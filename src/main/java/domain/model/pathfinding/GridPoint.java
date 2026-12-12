package domain.model.pathfinding;

/**
 * A cell of a grid.
 *
 * @param col column, &gt;= 0
 * @param row row, &gt;= 0
 */
public record GridPoint(int col, int row) {

    /** @throws IllegalArgumentException if col or row is negative */
    public GridPoint {
        if (col < 0 || row < 0) {
            throw new IllegalArgumentException("Negative grid point: " + col + "," + row);
        }
    }

    /** @return number of horizontal plus vertical steps to the other point */
    public int manhattanDistance(GridPoint other) {
        return Math.abs(col - other.col) + Math.abs(row - other.row);
    }
}
