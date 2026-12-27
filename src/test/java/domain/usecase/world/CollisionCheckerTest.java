package domain.usecase.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.entity.Entity;
import domain.usecase.map.TileMap;

/** Collisions are pure logic now: a tile map, a world and entities, no game window. */
class CollisionCheckerTest {

    private static final int TILE = 48;
    private static final int WALL = 1;

    private final TileMap tileMap = new TileMap(1, 2);
    private final World world = new World();
    private final Entity player = walker(5, 5, Direction.DOWN);
    private final CollisionChecker checker = new CollisionChecker(
            new GameDimensions(TILE, new GridSize(5, 5)), tileMap, world, () -> player);

    private static Entity walker(int col, int row, Direction direction) {
        Entity entity = new Entity(null);
        entity.worldX = col * TILE;
        entity.worldY = row * TILE;
        entity.direction = direction;
        entity.speed = 4;
        return entity;
    }

    @Test
    void walkingIntoAWallIsBlocked() {
        int[][] layout = new int[10][10];
        layout[3][2] = WALL;
        tileMap.setLayout(0, layout);
        tileMap.setSolid(WALL, true);
        Entity entity = walker(2, 2, Direction.RIGHT);

        checker.checkTile(entity);

        assertTrue(entity.collisionOn);
    }

    @Test
    void walkingOnFloorIsFree() {
        tileMap.setLayout(0, new int[10][10]);
        Entity entity = walker(2, 2, Direction.RIGHT);
        checker.checkTile(entity);
        assertFalse(entity.collisionOn);
    }

    @Test
    void nobodyWalksOffTheMap() {
        Entity entity = walker(0, 4, Direction.LEFT);
        checker.checkTile(entity);
        assertTrue(entity.collisionOn);
    }

    @Test
    void walkingIntoAnotherEntityReturnsItsSlot() {
        world.monsters[0][7] = walker(3, 2, Direction.DOWN);
        Entity entity = walker(2, 2, Direction.RIGHT);

        assertEquals(7, checker.checkEntity(entity, world.monsters));
        assertTrue(entity.collisionOn);
    }

    @Test
    void touchingThePlayerIsDetected() {
        Entity monster = walker(5, 4, Direction.DOWN);
        assertTrue(checker.checkPlayer(monster));
        assertFalse(checker.checkPlayer(walker(1, 1, Direction.DOWN)));
    }
}
