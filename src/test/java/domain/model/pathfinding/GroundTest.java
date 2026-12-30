package domain.model.pathfinding;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GroundTest {

    @Test
    void nothingOutsideTheGridIsFree() {
        Ground ground = new Ground(3, 2, tile -> tile.col() == 1);

        assertTrue(ground.isFree(2, 1));
        assertFalse(ground.isFree(1, 1));
        assertFalse(ground.isFree(3, 1));
        assertFalse(ground.isFree(-1, 0));
    }

    @Test
    void thereIsNoGroundWithoutTiles() {
        assertThrows(IllegalArgumentException.class, () -> new Ground(0, 4, tile -> false));
    }
}
