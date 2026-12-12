package domain.model.gateways;

import domain.model.game.GameMap;

/** Contract for reading the tile layout of a map. */
public interface MapLoader {

    /**
     * @param map     which map to read, not null
     * @param columns number of columns the map must have, &gt;= 1
     * @param rows    number of rows the map must have, &gt;= 1
     * @return tile numbers indexed as [column][row]; never null
     * @throws NullPointerException     if map is null
     * @throws IllegalArgumentException if columns or rows is less than 1
     * @throws domain.model.exceptions.TechnicalException MAP_NOT_FOUND, MAP_NOT_READABLE or MAP_INVALID
     */
    int[][] load(GameMap map, int columns, int rows);
}
