package domain.model.game;

import domain.model.validation.Preconditions;

/**
 * A size measured in tiles.
 *
 * @param columns &gt;= 1
 * @param rows    &gt;= 1
 */
public record GridSize(int columns, int rows) {

    /** @throws IllegalArgumentException if columns or rows is below 1 */
    public GridSize {
        Preconditions.requirePositive(columns, "columns");
        Preconditions.requirePositive(rows, "rows");
    }
}
