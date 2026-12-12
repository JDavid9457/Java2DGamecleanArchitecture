package domain.model.geometry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.EnumSet;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DirectionTest {

    @ParameterizedTest
    @CsvSource({ "UP, DOWN", "DOWN, UP", "LEFT, RIGHT", "RIGHT, LEFT" })
    void oppositeReturnsTheReverseDirection(Direction direction, Direction expected) {
        assertEquals(expected, direction.opposite());
    }

    @ParameterizedTest
    @CsvSource({ "UP, 0, -1", "DOWN, 0, 1", "LEFT, -1, 0", "RIGHT, 1, 0" })
    void stepUsesScreenCoordinates(Direction direction, int dx, int dy) {
        assertEquals(dx, direction.dx());
        assertEquals(dy, direction.dy());
    }

    @Test
    void randomCanReturnEveryDirection() {
        Random random = new Random(42);
        Set<Direction> seen = EnumSet.noneOf(Direction.class);
        for (int i = 0; i < 100; i++) {
            seen.add(Direction.random(random));
        }
        assertEquals(EnumSet.allOf(Direction.class), seen);
    }

    @Test
    void randomRejectsNull() {
        assertThrows(NullPointerException.class, () -> Direction.random(null));
    }
}
