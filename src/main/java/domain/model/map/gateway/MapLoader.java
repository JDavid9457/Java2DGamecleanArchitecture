package domain.model.map.gateway;

import java.util.List;

import domain.model.game.GameMap;
import domain.model.game.Placement;

/** Contract for reading the tile layout of a map. */
public interface MapLoader {

    /**
     * Each map is as big as its file says.
     *
     * @param map which map to read, not null
     * @return tile numbers indexed as [column][row]: a rectangle of at least 1x1; never null
     * @throws NullPointerException if map is null
     * @throws domain.model.exceptions.TechnicalException MAP_NOT_FOUND, MAP_NOT_READABLE or MAP_INVALID
     */
    int[][] load(GameMap map);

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
