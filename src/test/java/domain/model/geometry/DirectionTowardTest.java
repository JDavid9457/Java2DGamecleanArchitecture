package domain.model.geometry;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DirectionTowardTest {

    @Test
    void theLongerSideOfTheStepWins() {
        assertEquals(Direction.RIGHT, Direction.toward(10, 3));
        assertEquals(Direction.LEFT, Direction.toward(-10, -3));
        assertEquals(Direction.DOWN, Direction.toward(2, 20));
        assertEquals(Direction.UP, Direction.toward(-2, -20));
    }

    @Test
    void aTieGoesToTheSides() {
        assertEquals(Direction.LEFT, Direction.toward(-5, 5));
        assertEquals(Direction.RIGHT, Direction.toward(0, 0));
    }
}
