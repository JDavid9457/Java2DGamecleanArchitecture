package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.entity.Player;
import domain.usecase.item.Axe;
import domain.usecase.item.Pickaxe;
import domain.usecase.map.BreakableTiles;
import org.junit.jupiter.api.Test;

/** The pickaxe breaks rocks; the axe does not, and the pickaxe does not cut trees. */
class BreakRockTest {

    private static final int TILE = 48;
    private static final int GRASS = 10;
    private static final int SAND = 26;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();
    private final int col = player.worldX / TILE;
    private final int row = player.worldY / TILE;

    private void tileRightOfPlayer(int number) {
        int[][] layout = new int[120][120];
        layout[col + 1][row] = number;
        game.tileMap().setLayout(game.world().currentMap(), layout);
        player.direction = Direction.RIGHT;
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

    private int tileRight() {
        return game.tileMap().tileAt(game.world().currentMap(), col + 1, row);
    }

    @Test
    void threePickaxeSwingsBreakARockOnGrass() {
        tileRightOfPlayer(BreakableTiles.ROCK_ON_GRASS);
        player.equip(new Pickaxe(game.events()));

        swing(2);
        assertEquals(BreakableTiles.ROCK_ON_GRASS, tileRight());

        swing(1);
        assertEquals(GRASS, tileRight());
    }

    @Test
    void aRockOnSandLeavesSand() {
        tileRightOfPlayer(BreakableTiles.ROCK_ON_SAND);
        player.equip(new Pickaxe(game.events()));

        swing(3);

        assertEquals(SAND, tileRight());
    }

    @Test
    void theAxeDoesNotBreakRocks() {
        tileRightOfPlayer(BreakableTiles.ROCK_ON_GRASS);
        player.equip(new Axe(game.events()));

        swing(5);

        assertEquals(BreakableTiles.ROCK_ON_GRASS, tileRight());
    }

    @Test
    void thePickaxeDoesNotCutTrees() {
        tileRightOfPlayer(BreakableTiles.TREE);
        player.equip(new Pickaxe(game.events()));

        swing(6);

        assertEquals(BreakableTiles.TREE, tileRight());
    }
}
