package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;
import infrastructure.drivenadapters.render.TileCatalog;

/** A robot on the player's side does not lose them. */
class FollowTest {

    private static final int TILE = 48;
    private static final int ENOUGH = 1200;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final RobotUseCase robotUseCase = new RobotUseCase(game);

    @BeforeEach
    void onlyTheRobot() {
        TileCatalog.definitions().forEach(tile -> game.tileMap().setSolid(tile.number(), tile.solid()));
        Arrays.fill(game.world().monstersHere(), null);
        game.world().monstersHere()[0] = robotUseCase;
        robotUseCase.takeOver();
    }

    // Behind the computer of the square, coming back from afar, in the middle of the village
    @ParameterizedTest
    @CsvSource({ "43, 52, 55, 52", "38, 52, 60, 71", "13, 11, 16, 16", "42, 56, 48, 46" })
    void itGoesRoundWhatIsInTheWay(int col, int row, int robotCol, int robotRow) {
        playerUseCase.moveTo(col * TILE, row * TILE);
        robotUseCase.moveTo(robotCol * TILE, robotRow * TILE);

        for (int i = 0; i < ENOUGH && robotUseCase.senses().tilesToPlayer() > 3; i++) {
            robotUseCase.update();
        }

        assertTrue(robotUseCase.senses().tilesToPlayer() <= 3, "it is " + robotUseCase.senses().tilesToPlayer()
                + " tiles away");
    }

    @Test
    void itKeepsUpWithAPlayerWhoDoesNotStop() {
        playerUseCase.moveTo(48 * TILE, 56 * TILE);
        robotUseCase.moveTo(46 * TILE, 56 * TILE);
        playerUseCase.face(Direction.RIGHT);

        for (int i = 0; i < 300; i++) {
            playerUseCase.moveTo(playerUseCase.worldX() + 4, playerUseCase.worldY());
            robotUseCase.update();
            assertTrue(robotUseCase.senses().tilesToPlayer() < 6.5, "it is " + robotUseCase.senses().tilesToPlayer()
                    + " tiles away");
        }
    }

    @Test
    void itLeavesAnEnemyBehindToComeBack() {
        playerUseCase.moveTo(48 * TILE, 56 * TILE);
        robotUseCase.moveTo(56 * TILE, 56 * TILE);
        ZombieUseCase zombieUseCase = new ZombieUseCase(game);
        zombieUseCase.moveTo(60 * TILE, 55 * TILE);
        game.world().monstersHere()[1] = zombieUseCase;

        for (int i = 0; i < 240 && robotUseCase.senses().tilesToPlayer() > 3.5; i++) {
            robotUseCase.update();
        }

        assertTrue(robotUseCase.senses().tilesToPlayer() <= 3.5);
    }
}
