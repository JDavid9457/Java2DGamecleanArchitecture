package domain.usecase.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.map.TileMapUseCase;

/** Collisions are pure logic now: a tile map, a world and entities, no game window. */
class CollisionCheckerUseCaseTest {

    private static final int TILE = 48;
    private static final int WALL = 1;

    private final TileMapUseCase tileMapUseCase = new TileMapUseCase(1, 2);
    private final WorldUseCase worldUseCase = new WorldUseCase();
    private final EntityUseCase player = walker(5, 5, Direction.DOWN);
    private final CollisionCheckerUseCase checker = new CollisionCheckerUseCase(
            new GameDimensions(TILE, new GridSize(5, 5)), tileMapUseCase, worldUseCase, () -> player);

    private static EntityUseCase walker(int col, int row, Direction direction) {
        EntityUseCase entityUseCase = new EntityUseCase(null);
        entityUseCase.moveTo(col * TILE, row * TILE);
        entityUseCase.pushBack(direction, 4);
        return entityUseCase;
    }

    @Test
    void walkingIntoAWallIsBlocked() {
        int[][] layout = new int[10][10];
        layout[3][2] = WALL;
        tileMapUseCase.setLayout(0, layout);
        tileMapUseCase.setSolid(WALL, true);
        EntityUseCase entityUseCase = walker(2, 2, Direction.RIGHT);

        checker.checkTile(entityUseCase);

        assertTrue(entityUseCase.isBlocked());
    }

    @Test
    void walkingOnFloorIsFree() {
        tileMapUseCase.setLayout(0, new int[10][10]);
        EntityUseCase entityUseCase = walker(2, 2, Direction.RIGHT);
        checker.checkTile(entityUseCase);
        assertFalse(entityUseCase.isBlocked());
    }

    @Test
    void nobodyWalksOffTheMap() {
        EntityUseCase entityUseCase = walker(0, 4, Direction.LEFT);
        checker.checkTile(entityUseCase);
        assertTrue(entityUseCase.isBlocked());
    }

    @Test
    void walkingIntoAnotherEntityReturnsItsSlot() {
        worldUseCase.monsters[0][7] = walker(3, 2, Direction.DOWN);
        EntityUseCase entityUseCase = walker(2, 2, Direction.RIGHT);

        assertEquals(7, checker.checkEntity(entityUseCase, worldUseCase.monsters));
        assertTrue(entityUseCase.isBlocked());
    }

    @Test
    void touchingThePlayerIsDetected() {
        EntityUseCase monster = walker(5, 4, Direction.DOWN);
        assertTrue(checker.checkPlayer(monster));
        assertFalse(checker.checkPlayer(walker(1, 1, Direction.DOWN)));
    }
}
