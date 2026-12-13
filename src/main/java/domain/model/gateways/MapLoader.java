package domain.model.gateways;

import java.util.List;

import domain.model.game.GameMap;
import domain.model.game.Placement;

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

    /**
     * What is on the map when a new game starts: items, NPCs, monsters and
     * breakable tiles, each in its tile.
     *
     * @param map the map, not null
     * @return the placements in the order they are written; empty if the map has none. Unmodifiable
     * @throws NullPointerException if map is null
     * @throws domain.model.exceptions.TechnicalException MAP_INVALID if the content is badly written
     */
    List<Placement> placements(GameMap map);
}
