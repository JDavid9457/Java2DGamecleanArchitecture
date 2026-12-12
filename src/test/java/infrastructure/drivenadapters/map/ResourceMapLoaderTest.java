package infrastructure.drivenadapters.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.model.exceptions.TechnicalException;
import domain.model.game.GameMap;
import domain.model.gateways.MapLoader;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ResourceMapLoaderTest {

    private final MapLoader loader = new ResourceMapLoader();

    // The real maps shipped with the game must be complete 50x50 grids
    @ParameterizedTest
    @EnumSource(GameMap.class)
    void everyGameMapLoads(GameMap map) {
        int[][] tiles = loader.load(map, 50, 50);

        assertEquals(50, tiles.length);
        assertEquals(50, tiles[0].length);
    }

    @ParameterizedTest
    @EnumSource(GameMap.class)
    void askingForABiggerMapThanTheFileIsAnError(GameMap map) {
        assertThrows(TechnicalException.class, () -> loader.load(map, 50, 500));
    }
}
