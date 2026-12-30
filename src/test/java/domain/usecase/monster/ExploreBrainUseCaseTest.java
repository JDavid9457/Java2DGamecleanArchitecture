package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.hack.HackOrder;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;

/** A robot told to explore draws the map on its own and comes back. */
class ExploreBrainUseCaseTest {

    private static final int TILE = 48;
    private static final int SIDE = 40;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final RobotUseCase robotUseCase = new RobotUseCase(game);

    // A meadow of 40x40 cut by a wall with a hole at the bottom; the player and the robot on the left
    @BeforeEach
    void aMeadowCutByAWall() {
        int[][] layout = new int[SIDE][SIDE];
        for (int row = 0; row < SIDE - 2; row++) {
            layout[20][row] = 1;
        }
        game.tileMap().setSolid(1, true);
        game.tileMap().setLayout(0, layout);
        game.player().moveTo(5 * TILE, 5 * TILE);
        robotUseCase.moveTo(7 * TILE, 5 * TILE);
        game.world().monstersHere()[0] = robotUseCase;
        robotUseCase.takeOver();
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            game.world().update();
        }
    }

    @Test
    void itSeesTheWholeMapAndComesBack() {
        robotUseCase.obey(HackOrder.EXPLORE);
        assertFalse(game.explored().isExplored(0, 35, 5));

        for (int i = 0; i < 200 && robotUseCase.brain() instanceof ExploreBrainUseCase; i++) {
            frames(60);
        }

        for (int col = 0; col < SIDE; col++) {
            for (int row = 0; row < SIDE; row++) {
                boolean wall = game.tileMap().isSolid(0, col, row);
                assertTrue(wall || game.explored().isExplored(0, col, row), col + "," + row);
            }
        }
        assertInstanceOf(GuardBrainUseCase.class, robotUseCase.brain());
        frames(40 * 60);
        assertTrue(robotUseCase.senses().tilesToPlayer() < 4, "at " + robotUseCase.senses().tilesToPlayer() + " tiles");
    }

    @Test
    void badlyDamagedItStopsExploring() {
        robotUseCase.obey(HackOrder.EXPLORE);
        robotUseCase.life().drain(robotUseCase.life().max() - 3);

        frames(1);

        assertInstanceOf(GuardBrainUseCase.class, robotUseCase.brain());
    }

    @Test
    void exploringItDoesNotGoThroughDoorsWithThePlayer() {
        assertTrue(robotUseCase.followsPlayer());

        robotUseCase.obey(HackOrder.EXPLORE);

        assertFalse(robotUseCase.followsPlayer());
    }
}
