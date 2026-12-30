package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;

/** A robot only looks ahead: the player can come up to it from behind. */
class EyesUseCaseTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final RobotUseCase robotUseCase = new RobotUseCase(game);

    private boolean noticesAt(double tiles, Direction facing) {
        robotUseCase.moveTo((int) (playerUseCase.worldX() + tiles * TILE), playerUseCase.worldY());
        robotUseCase.face(facing);
        robotUseCase.setAction();
        return robotUseCase.isOnGuard();
    }

    @Test
    void itSeesThePlayerAhead() {
        assertTrue(noticesAt(5, Direction.LEFT));
    }

    @Test
    void itDoesNotSeeBehindNorBesideIt() {
        assertFalse(noticesAt(2, Direction.RIGHT));
        assertFalse(noticesAt(2, Direction.UP));
    }

    @Test
    void rightNextToItItHearsThePlayer() {
        assertTrue(noticesAt(1, Direction.RIGHT));
    }

    @Test
    void itDoesNotSeeThroughAWall() {
        int[][] layout = new int[120][120];
        game.tileMap().setSolid(1, true);
        layout[playerUseCase.worldX() / TILE + 2][playerUseCase.worldY() / TILE] = 1;
        game.tileMap().setLayout(game.world().currentMap(), layout);

        assertFalse(noticesAt(4, Direction.LEFT));
    }

    @Test
    void oneThatSmellsNoticesThePlayerWhicheverWayItFaces() {
        GreenSlimeUseCase slime = new GreenSlimeUseCase(game);
        slime.moveTo(playerUseCase.worldX() + 3 * TILE, playerUseCase.worldY());
        slime.face(Direction.RIGHT);

        assertTrue(EyesUseCase.ALL_ROUND.notice(slime));
        assertFalse(EyesUseCase.FORWARD.notice(slime));
    }
}
