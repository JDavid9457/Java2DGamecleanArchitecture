package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.AxeUseCase;
import domain.usecase.item.PickaxeUseCase;
import domain.usecase.map.BreakableTilesUseCase;
import org.junit.jupiter.api.Test;

/** The pickaxe breaks rocks; the axe does not, and the pickaxe does not cut trees. */
class BreakRockTest {

    private static final int TILE = 48;
    private static final int GRASS = 10;
    private static final int SAND = 26;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final int col = playerUseCase.worldX() / TILE;
    private final int row = playerUseCase.worldY() / TILE;

    private void tileRightOfPlayer(int number) {
        int[][] layout = new int[120][120];
        layout[col + 1][row] = number;
        game.tileMap().setLayout(game.world().currentMap(), layout);
        playerUseCase.face(Direction.RIGHT);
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

    private int tileRight() {
        return game.tileMap().tileAt(game.world().currentMap(), col + 1, row);
    }

    @Test
    void threePickaxeSwingsBreakARockOnGrass() {
        tileRightOfPlayer(BreakableTilesUseCase.ROCK_ON_GRASS);
        playerUseCase.equip(new PickaxeUseCase(game.events()));

        swing(2);
        assertEquals(BreakableTilesUseCase.ROCK_ON_GRASS, tileRight());

        swing(1);
        assertEquals(GRASS, tileRight());
    }

    @Test
    void aRockOnSandLeavesSand() {
        tileRightOfPlayer(BreakableTilesUseCase.ROCK_ON_SAND);
        playerUseCase.equip(new PickaxeUseCase(game.events()));

        swing(3);

        assertEquals(SAND, tileRight());
    }

    @Test
    void theAxeDoesNotBreakRocks() {
        tileRightOfPlayer(BreakableTilesUseCase.ROCK_ON_GRASS);
        playerUseCase.equip(new AxeUseCase(game.events()));

        swing(5);

        assertEquals(BreakableTilesUseCase.ROCK_ON_GRASS, tileRight());
    }

    @Test
    void thePickaxeDoesNotCutTrees() {
        tileRightOfPlayer(BreakableTilesUseCase.TREE);
        playerUseCase.equip(new PickaxeUseCase(game.events()));

        swing(6);

        assertEquals(BreakableTilesUseCase.TREE, tileRight());
    }
}
