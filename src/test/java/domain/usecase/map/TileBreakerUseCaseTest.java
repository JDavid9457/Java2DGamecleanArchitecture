package domain.usecase.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import domain.model.game.Material;
import domain.model.map.TileSpot;
import domain.model.save.SaveSection;
import domain.usecase.map.BreakableTilesUseCase.Breakable;
import domain.usecase.map.TileBreakerUseCase.Result;

class TileBreakerUseCaseTest {

    private static final Breakable TREE = BreakableTilesUseCase.of(BreakableTilesUseCase.TREE).orElseThrow();
    private static final TileSpot SPOT = new TileSpot(0, 2, 3);

    private final TileMapUseCase tileMapUseCase = new TileMapUseCase(1, 50);
    private int reloads;
    private final TileBreakerUseCase breaker = new TileBreakerUseCase(tileMapUseCase, this::reload);

    // What reading the map file again gives: a tree at SPOT
    private void reload() {
        reloads++;
        int[][] layout = new int[5][5];
        layout[SPOT.col()][SPOT.row()] = BreakableTilesUseCase.TREE;
        tileMapUseCase.setLayout(0, layout);
    }

    TileBreakerUseCaseTest() {
        reload();
    }

    @Test
    void aTreeTakesItsHitsThenBecomesAStump() {
        for (int swing = 1; swing < TREE.hits(); swing++) {
            assertEquals(Result.HIT, breaker.hit(SPOT, TREE, 1, swing));
        }
        assertEquals(BreakableTilesUseCase.TREE, tileMapUseCase.tileAt(0, 2, 3));

        assertEquals(Result.BROKEN, breaker.hit(SPOT, TREE, 1, TREE.hits()));

        assertEquals(BreakableTilesUseCase.STUMP, tileMapUseCase.tileAt(0, 2, 3));
    }

    @Test
    void aSwingCountsOnlyOnce() {
        breaker.hit(SPOT, TREE, 1, 7);

        assertEquals(Result.NOTHING, breaker.hit(SPOT, TREE, 1, 7));
        assertEquals(1, breaker.hitsOn(SPOT));
    }

    @Test
    void aStrongerToolNeedsFewerSwings() {
        assertEquals(Result.HIT, breaker.hit(SPOT, TREE, 3, 1));
        assertEquals(Result.BROKEN, breaker.hit(SPOT, TREE, 3, 2));
    }

    @Test
    void resetMakesEverythingGrowBack() {
        breaker.hit(SPOT, TREE, 10, 1);

        breaker.reset();

        assertEquals(BreakableTilesUseCase.TREE, tileMapUseCase.tileAt(0, 2, 3));
        assertEquals(0, breaker.hitsOn(SPOT));
    }

    @Test
    void savedGamesKeepBrokenTiles() {
        breaker.hit(SPOT, TREE, 10, 1);
        SaveSection saved = new SaveSection();
        breaker.writeTo(saved);
        breaker.reset();

        breaker.readFrom(saved);

        assertEquals(BreakableTilesUseCase.STUMP, tileMapUseCase.tileAt(0, 2, 3));
    }

    @Test
    void anOldSaveWithoutTheSectionLeavesTheMapsAsInTheirFiles() {
        breaker.hit(SPOT, TREE, 10, 1);

        breaker.readFrom(new SaveSection());

        assertEquals(BreakableTilesUseCase.TREE, tileMapUseCase.tileAt(0, 2, 3));
    }

    @Test
    void damagedLinesAreSkipped() {
        SaveSection saved = new SaveSection().putStrings("tiles", List.of("x,1,1,47", "0,99,99,47", "0,-1,1,47",
                "nonsense"));

        breaker.readFrom(saved);

        assertEquals(BreakableTilesUseCase.TREE, tileMapUseCase.tileAt(0, 2, 3));
    }

    @Test
    void aToolWithNoPowerIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> breaker.hit(SPOT, TREE, 0, 1));
    }

    @Test
    void woodIsCutAndStoneIsBroken() {
        assertEquals(Material.WOOD, TREE.material());
        assertEquals(Material.STONE, BreakableTilesUseCase.of(BreakableTilesUseCase.ROCK_ON_GRASS).orElseThrow()
                .material());
        assertEquals(true, BreakableTilesUseCase.of(10).isEmpty());
    }
}
