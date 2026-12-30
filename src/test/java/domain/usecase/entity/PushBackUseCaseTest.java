package domain.usecase.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.model.pathfinding.GridPoint;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.monster.ZombieUseCase;

/** A hit pushes an enemy back, but never into a wall nor out of the map. */
class PushBackUseCaseTest {

    private static final int TILE = 48;
    private static final int LAST_ROW = 19;
    private static final int POWER = 10;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final ZombieUseCase zombieUseCase = new ZombieUseCase(game);

    @BeforeEach
    void aSmallMapWithAZombieAtItsBottom() {
        game.tileMap().setLayout(game.world().currentMap(), new int[LAST_ROW + 1][LAST_ROW + 1]);
        playerUseCase.moveTo(10 * TILE, 10 * TILE);
        zombieUseCase.moveTo(10 * TILE, LAST_ROW * TILE);
    }

    private void pushTowards(Direction way) {
        playerUseCase.face(way);
        zombieUseCase.pushBack(way, POWER);
    }

    private void letItSlide() {
        for (int frame = 0; frame < 60 && zombieUseCase.isPushedBack(); frame++) {
            zombieUseCase.update();
        }
        assertFalse(zombieUseCase.isPushedBack());
    }

    @Test
    void turningRoundDoesNotChangeWhereTheEnemyGoes() {
        pushTowards(Direction.LEFT);
        playerUseCase.face(Direction.DOWN);

        letItSlide();

        assertEquals(LAST_ROW * TILE, zombieUseCase.worldY(), "it was pushed out of the map");
        assertTrue(zombieUseCase.worldX() < 10 * TILE);
    }

    @Test
    void lookingAnotherWayDoesNotTakeItThroughTheWall() {
        pushTowards(Direction.DOWN);
        zombieUseCase.face(Direction.LEFT); // Its reaction to the hit

        letItSlide();

        assertTrue(zombieUseCase.solidBoxInWorld().bottom() < (LAST_ROW + 1) * TILE, "it was pushed out of the map");
    }

    @Test
    void thereIsNoWayToOrFromOutsideTheMap() {
        GridPoint inside = new GridPoint(10, LAST_ROW);
        GridPoint outside = new GridPoint(10, LAST_ROW + 1);

        assertTrue(game.pathFinder().findPath(inside, outside).isEmpty());
        assertTrue(game.pathFinder().findPath(outside, inside).isEmpty());
    }
}
