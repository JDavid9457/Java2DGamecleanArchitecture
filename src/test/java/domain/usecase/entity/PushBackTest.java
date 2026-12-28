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
import domain.usecase.GameContext;
import domain.usecase.monster.Zombie;

/** A hit pushes an enemy back, but never into a wall nor out of the map. */
class PushBackTest {

    private static final int TILE = 48;
    private static final int LAST_ROW = 19;
    private static final int POWER = 10;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();
    private final Zombie zombie = new Zombie(game);

    @BeforeEach
    void aSmallMapWithAZombieAtItsBottom() {
        game.tileMap().setLayout(game.world().currentMap(), new int[LAST_ROW + 1][LAST_ROW + 1]);
        player.moveTo(10 * TILE, 10 * TILE);
        zombie.moveTo(10 * TILE, LAST_ROW * TILE);
    }

    private void pushTowards(Direction way) {
        player.face(way);
        zombie.pushBack(way, POWER);
    }

    private void letItSlide() {
        for (int frame = 0; frame < 60 && zombie.isPushedBack(); frame++) {
            zombie.update();
        }
        assertFalse(zombie.isPushedBack());
    }

    @Test
    void turningRoundDoesNotChangeWhereTheEnemyGoes() {
        pushTowards(Direction.LEFT);
        player.face(Direction.DOWN);

        letItSlide();

        assertEquals(LAST_ROW * TILE, zombie.worldY(), "it was pushed out of the map");
        assertTrue(zombie.worldX() < 10 * TILE);
    }

    @Test
    void lookingAnotherWayDoesNotTakeItThroughTheWall() {
        pushTowards(Direction.DOWN);
        zombie.face(Direction.LEFT); // Its reaction to the hit

        letItSlide();

        assertTrue(zombie.solidBoxInWorld().bottom() < (LAST_ROW + 1) * TILE, "it was pushed out of the map");
    }

    @Test
    void thereIsNoWayToOrFromOutsideTheMap() {
        GridPoint inside = new GridPoint(10, LAST_ROW);
        GridPoint outside = new GridPoint(10, LAST_ROW + 1);

        assertTrue(game.pathFinder().findPath(inside, outside).isEmpty());
        assertTrue(game.pathFinder().findPath(outside, inside).isEmpty());
    }
}
