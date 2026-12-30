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
import domain.usecase.GameContext;

/** A robot told to explore draws the map on its own and comes back. */
class ExploreBrainTest {

    private static final int TILE = 48;
    private static final int SIDE = 40;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Robot robot = new Robot(game);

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
        robot.moveTo(7 * TILE, 5 * TILE);
        game.world().monstersHere()[0] = robot;
        robot.takeOver();
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            game.world().update();
        }
    }

    @Test
    void itSeesTheWholeMapAndComesBack() {
        robot.obey(HackOrder.EXPLORE);
        assertFalse(game.explored().isExplored(0, 35, 5));

        for (int i = 0; i < 200 && robot.brain() instanceof ExploreBrain; i++) {
            frames(60);
        }

        for (int col = 0; col < SIDE; col++) {
            for (int row = 0; row < SIDE; row++) {
                boolean wall = game.tileMap().isSolid(0, col, row);
                assertTrue(wall || game.explored().isExplored(0, col, row), col + "," + row);
            }
        }
        assertInstanceOf(GuardBrain.class, robot.brain());
        frames(40 * 60);
        assertTrue(robot.senses().tilesToPlayer() < 4, "at " + robot.senses().tilesToPlayer() + " tiles");
    }

    @Test
    void badlyDamagedItStopsExploring() {
        robot.obey(HackOrder.EXPLORE);
        robot.life().drain(robot.life().max() - 3);

        frames(1);

        assertInstanceOf(GuardBrain.class, robot.brain());
    }

    @Test
    void exploringItDoesNotGoThroughDoorsWithThePlayer() {
        assertTrue(robot.followsPlayer());

        robot.obey(HackOrder.EXPLORE);

        assertFalse(robot.followsPlayer());
    }
}
