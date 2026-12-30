package infrastructure.drivenadapters.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import domain.model.game.GameMap;
import domain.usecase.map.TileMapUseCase;
import infrastructure.drivenadapters.map.ResourceMapLoader;

class TileCatalogTest {

    private static final List<TileDefinition> TILES = TileCatalog.definitions();
    private static final Map<Integer, TileDefinition> BY_NUMBER = TILES.stream()
            .collect(Collectors.toMap(TileDefinition::number, Function.identity()));

    @Test
    void numbersAreOrderedAndNotRepeated() {
        for (int i = 1; i < TILES.size(); i++) {
            assertTrue(TILES.get(i - 1).number() < TILES.get(i).number(), "after " + TILES.get(i - 1));
        }
    }

    @Test
    void everyNumberFitsInTheTileMap() {
        assertTrue(TILES.stream().allMatch(tile -> tile.number() < TileMapUseCase.TILE_KINDS));
    }

    @Test
    void numbersGoFromZeroToTheLastOneWithoutGaps() {
        assertEquals(0, TILES.get(0).number());
        assertEquals(TILES.size() - 1, TILES.get(TILES.size() - 1).number());
    }

    @Test
    void everyTileHasItsImage() {
        ImageLoader loader = new ImageLoader();
        TILES.forEach(tile -> loader.load("/res/tiles/", tile.image(), 1, 1));
    }

    @ParameterizedTest
    @EnumSource(GameMap.class)
    void everyNumberUsedInTheMapsIsATile(GameMap map) {
        int[][] layout = new ResourceMapLoader().load(map);

        Arrays.stream(layout).flatMapToInt(Arrays::stream).distinct()
                .forEach(number -> assertTrue(BY_NUMBER.containsKey(number), map + " uses tile " + number));
    }

    // water 12..25, wall, tree, table
    @ParameterizedTest
    @ValueSource(ints = { 12, 25, 40, 41, 44 })
    void waterWallsTreesAndTablesBlockTheWay(int number) {
        assertTrue(BY_NUMBER.get(number).solid());
    }

    // grass, road 26..38, earth, hut, floor
    @ParameterizedTest
    @ValueSource(ints = { 0, 11, 26, 38, 39, 42, 43 })
    void grassRoadsAndFloorsAreWalkable(int number) {
        assertFalse(BY_NUMBER.get(number).solid());
    }

    @Test
    void seriesImagesAreNumberedWithTwoDigits() {
        assertEquals("water00", BY_NUMBER.get(12).image());
        assertEquals("water13", BY_NUMBER.get(25).image());
        assertEquals("road12", BY_NUMBER.get(38).image());
    }
}
