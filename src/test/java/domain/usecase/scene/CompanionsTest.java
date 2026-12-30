package domain.usecase.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.pathfinding.GridPoint;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.monster.Robot;

/** A hacked robot is not lost: not through a door, nor when the monsters come back. */
class CompanionsTest {

    private static final int TILE = 48;
    private static final int INSIDE = 1;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Robot robot = new Robot(game);

    @BeforeEach
    void anAlly() {
        game.placeAllEntities();
        robot.moveTo(game.player().worldX() + 3 * TILE, game.player().worldY());
        game.world().monstersHere()[0] = robot;
        robot.takeOver();
    }

    private boolean isOn(int map) {
        return Arrays.asList(game.world().monsters[map]).contains(robot);
    }

    private void goInside() {
        new Companions(game).travel(() -> {
            game.world().goToMap(INSIDE);
            game.player().moveTo(12 * TILE, 13 * TILE);
        });
    }

    @Test
    void itComesThroughTheDoorAndAppearsBesideThePlayer() {
        goInside();

        assertTrue(isOn(INSIDE));
        assertFalse(isOn(0));
        assertTrue(robot.senses().tilesToPlayer() < 3);
        assertFalse(robot.solidBoxInWorld().intersects(game.player().solidBoxInWorld()));
    }

    @Test
    void sentToGuardAPlaceItStaysThere() {
        robot.goTo(new GridPoint(50, 50));

        goInside();

        assertTrue(isOn(0));
    }

    @Test
    void itIsStillThereWhenTheMonstersComeBack() {
        game.assetSetter().bringMonstersBack();

        assertTrue(isOn(0));
    }

    @Test
    void afterDyingIndoorsBothAreBackOnTheWorldMap() {
        goInside();

        game.retry();

        assertEquals(0, game.world().currentMap());
        assertTrue(isOn(0));
        assertFalse(isOn(INSIDE));
        assertTrue(robot.senses().tilesToPlayer() < 3);
    }

    @Test
    void aNewGameStartsWithoutIt() {
        game.restart();

        assertFalse(isOn(0));
        assertEquals(0, Arrays.stream(game.world().monsters[0])
                .filter(monster -> monster != null && monster.isOnPlayersSide()).count());
    }
}
