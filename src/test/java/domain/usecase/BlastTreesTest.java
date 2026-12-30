package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.entity.ExplosionUseCase;
import domain.usecase.map.BreakableTilesUseCase;
import domain.usecase.projectile.GrenadeUseCase;
import domain.usecase.tile.DryTreeUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** A grenade brings down the trees around it, and only them. */
class BlastTreesTest {

    private static final int TILE = 48;
    private static final int COL = 20;
    private static final int ROW = 20;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final GrenadeUseCase grenade = new GrenadeUseCase(game);

    @BeforeEach
    void treesAround() {
        int[][] layout = new int[50][50];
        layout[COL + 1][ROW] = BreakableTilesUseCase.TREE;
        layout[COL - 1][ROW - 1] = BreakableTilesUseCase.TREE;
        layout[COL + 3][ROW] = BreakableTilesUseCase.TREE;
        layout[COL][ROW + 1] = BreakableTilesUseCase.ROCK_ON_GRASS;
        game.tileMap().setLayout(game.world().currentMap(), layout);
        game.world().interactiveTilesHere()[0] = new DryTreeUseCase(game, COL, ROW - 1);
        grenade.launchFrom(game.player());
        grenade.moveTo(COL * TILE, ROW * TILE);
    }

    private int tileAt(int col, int row) {
        return game.tileMap().tileAt(game.world().currentMap(), col, row);
    }

    @Test
    void theTreesNearFallAndTheFarOnesAndTheRocksStand() {
        for (int i = 0; i < GrenadeUseCase.FUSE_FRAMES; i++) {
            grenade.moveTo(COL * TILE, ROW * TILE);
            grenade.update();
        }

        assertEquals(BreakableTilesUseCase.STUMP, tileAt(COL + 1, ROW));
        assertEquals(BreakableTilesUseCase.STUMP, tileAt(COL - 1, ROW - 1));
        assertEquals(BreakableTilesUseCase.TREE, tileAt(COL + 3, ROW));
        assertEquals(BreakableTilesUseCase.ROCK_ON_GRASS, tileAt(COL, ROW + 1));
        assertFalse(game.world().interactiveTilesHere()[0].isDestructible());
    }

    @Test
    void whatOthersBlowUpLeavesTheTrees() {
        ExplosionUseCase.at(game, grenade);

        assertEquals(BreakableTilesUseCase.TREE, tileAt(COL + 1, ROW));
    }
}
