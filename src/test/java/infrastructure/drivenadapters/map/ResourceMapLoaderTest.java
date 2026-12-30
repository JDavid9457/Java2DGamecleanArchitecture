package infrastructure.drivenadapters.map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;

import domain.model.game.GameMap;
import domain.model.game.Placement;
import domain.model.map.gateway.MapLoader;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.render.TileDefinition;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ResourceMapLoaderTest {

    private final MapLoader loader = new ResourceMapLoader();

    // Nothing may start inside a wall, a tree or the water, or outside the map
    @ParameterizedTest
    @EnumSource(GameMap.class)
    void everythingOnAMapStartsOnAWalkableTile(GameMap map) {
        int[][] tiles = loader.load(map);
        Set<Integer> solid = TileCatalog.definitions().stream().filter(TileDefinition::solid)
                .map(TileDefinition::number).collect(Collectors.toSet());

        for (Placement placement : loader.placements(map)) {
            assertTrue(placement.col() < tiles.length && placement.row() < tiles[0].length,
                    placement + " is outside " + map);
            assertFalse(solid.contains(tiles[placement.col()][placement.row()]),
                    placement + " starts on a solid tile");
        }
    }
}
