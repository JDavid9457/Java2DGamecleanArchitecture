package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.AxeUseCase;
import domain.usecase.item.ChainsawUseCase;
import domain.usecase.map.BreakableTilesUseCase;
import domain.usecase.tile.DryTreeUseCase;
import org.junit.jupiter.api.Test;

/** Swinging the axe at a green tree cuts it down; the sword does nothing to it. */
class CutTreeTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final int col = playerUseCase.worldX() / TILE;
    private final int row = playerUseCase.worldY() / TILE;

    private void treeAt(int treeCol, int treeRow) {
        int[][] layout = new int[120][120];
        layout[treeCol][treeRow] = BreakableTilesUseCase.TREE;
        game.tileMap().setLayout(game.world().currentMap(), layout);
    }

    private void swing(int times) {
        for (int n = 0; n < times; n++) {
            playerUseCase.pressEnter();
            playerUseCase.update();
            while (playerUseCase.isAttacking()) {
                playerUseCase.update();
            }
        }
    }

    private int tileAt(int c, int r) {
        return game.tileMap().tileAt(game.world().currentMap(), c, r);
    }

    @Test
    void fourAxeSwingsCutDownATree() {
        treeAt(col + 1, row);
        playerUseCase.equip(new AxeUseCase(game.events()));
        playerUseCase.face(Direction.RIGHT);

        swing(3);
        assertEquals(BreakableTilesUseCase.TREE, tileAt(col + 1, row));

        swing(1);
        assertEquals(BreakableTilesUseCase.STUMP, tileAt(col + 1, row));
        assertFalse(game.tileMap().isSolid(game.world().currentMap(), col + 1, row));
    }

    @Test
    void itWorksFacingUpToo() {
        treeAt(col, row - 1);
        playerUseCase.equip(new AxeUseCase(game.events()));
        playerUseCase.face(Direction.UP);

        swing(4);

        assertEquals(BreakableTilesUseCase.STUMP, tileAt(col, row - 1));
    }

    @Test
    void theChainsawCutsATreeInTwoSwings() {
        treeAt(col + 1, row);
        playerUseCase.equip(new ChainsawUseCase(game.events()));
        playerUseCase.face(Direction.RIGHT);

        swing(1);
        assertEquals(BreakableTilesUseCase.TREE, tileAt(col + 1, row));

        swing(1);
        assertEquals(BreakableTilesUseCase.STUMP, tileAt(col + 1, row));
    }

    @Test
    void theChainsawCutsADryTreeInOneSwing() {
        treeAt(0, 0);
        DryTreeUseCase dry = new DryTreeUseCase(game, col + 1, row);
        game.world().interactiveTilesHere()[0] = dry;
        playerUseCase.equip(new ChainsawUseCase(game.events()));
        playerUseCase.face(Direction.RIGHT);

        swing(1);

        assertFalse(game.world().interactiveTilesHere()[0] instanceof DryTreeUseCase);
    }

    @Test
    void theSwordDoesNotCutTrees() {
        treeAt(col + 1, row);
        playerUseCase.face(Direction.RIGHT);

        swing(6);

        assertEquals(BreakableTilesUseCase.TREE, tileAt(col + 1, row));
    }

    @Test
    void aNewGameBringsTheTreesBack() {
        treeAt(col + 1, row);
        game.tileBreaker().hit(new domain.model.map.TileSpot(game.world().currentMap(), col + 1, row),
                BreakableTilesUseCase.of(BreakableTilesUseCase.TREE).orElseThrow(), 10, 1);

        game.restart();

        assertEquals(0, tileAt(col + 1, row)); // the fake map file has no tree there
    }
}
