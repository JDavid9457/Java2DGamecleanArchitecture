package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.entity.Player;
import domain.usecase.item.Axe;
import domain.usecase.item.Chainsaw;
import domain.usecase.tile.DryTree;
import domain.usecase.map.BreakableTiles;
import org.junit.jupiter.api.Test;

/** Swinging the axe at a green tree cuts it down; the sword does nothing to it. */
class CutTreeTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();
    private final int col = player.worldX / TILE;
    private final int row = player.worldY / TILE;

    private void treeAt(int treeCol, int treeRow) {
        int[][] layout = new int[120][120];
        layout[treeCol][treeRow] = BreakableTiles.TREE;
        game.tileMap().setLayout(game.world().currentMap(), layout);
    }

    private void swing(int times) {
        for (int n = 0; n < times; n++) {
            player.enterPressed = true;
            player.update();
            while (player.attacking) {
                player.update();
            }
        }
    }

    private int tileAt(int c, int r) {
        return game.tileMap().tileAt(game.world().currentMap(), c, r);
    }

    @Test
    void fourAxeSwingsCutDownATree() {
        treeAt(col + 1, row);
        player.equip(new Axe(game.events()));
        player.direction = Direction.RIGHT;

        swing(3);
        assertEquals(BreakableTiles.TREE, tileAt(col + 1, row));

        swing(1);
        assertEquals(BreakableTiles.STUMP, tileAt(col + 1, row));
        assertFalse(game.tileMap().isSolid(game.world().currentMap(), col + 1, row));
    }

    @Test
    void itWorksFacingUpToo() {
        treeAt(col, row - 1);
        player.equip(new Axe(game.events()));
        player.direction = Direction.UP;

        swing(4);

        assertEquals(BreakableTiles.STUMP, tileAt(col, row - 1));
    }

    @Test
    void theChainsawCutsATreeInTwoSwings() {
        treeAt(col + 1, row);
        player.equip(new Chainsaw(game.events()));
        player.direction = Direction.RIGHT;

        swing(1);
        assertEquals(BreakableTiles.TREE, tileAt(col + 1, row));

        swing(1);
        assertEquals(BreakableTiles.STUMP, tileAt(col + 1, row));
    }

    @Test
    void theChainsawCutsADryTreeInOneSwing() {
        treeAt(0, 0);
        DryTree dry = new DryTree(game, col + 1, row);
        game.world().interactiveTilesHere()[0] = dry;
        player.equip(new Chainsaw(game.events()));
        player.direction = Direction.RIGHT;

        swing(1);

        assertFalse(game.world().interactiveTilesHere()[0] instanceof DryTree);
    }

    @Test
    void theSwordDoesNotCutTrees() {
        treeAt(col + 1, row);
        player.direction = Direction.RIGHT;

        swing(6);

        assertEquals(BreakableTiles.TREE, tileAt(col + 1, row));
    }

    @Test
    void aNewGameBringsTheTreesBack() {
        treeAt(col + 1, row);
        game.tileBreaker().hit(new domain.usecase.map.TileSpot(game.world().currentMap(), col + 1, row),
                BreakableTiles.of(BreakableTiles.TREE).orElseThrow(), 10, 1);

        game.restart();

        assertEquals(0, tileAt(col + 1, row)); // the fake map file has no tree there
    }
}
