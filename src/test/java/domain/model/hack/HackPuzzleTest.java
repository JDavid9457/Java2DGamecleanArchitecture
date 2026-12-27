package domain.model.hack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import domain.model.geometry.Direction;
import domain.model.hack.HackPuzzle.Status;

class HackPuzzleTest {

    private final HackPuzzle puzzle = new HackPuzzle(List.of(Direction.UP, Direction.LEFT), 4);

    @Test
    void repeatingTheCodeInOrderSolvesIt() {
        assertEquals(Status.RUNNING, puzzle.enter(Direction.UP));
        assertEquals(1, puzzle.entered());

        assertEquals(Status.SOLVED, puzzle.enter(Direction.LEFT));
    }

    @Test
    void oneWrongArrowLosesIt() {
        assertEquals(Status.FAILED, puzzle.enter(Direction.DOWN));
        assertEquals(Status.FAILED, puzzle.enter(Direction.UP));
        assertEquals(0, puzzle.entered());
    }

    @Test
    void itIsLostWhenTheTimeIsUp() {
        puzzle.tick();
        puzzle.tick();
        assertEquals(0.5, puzzle.timeLeft());
        puzzle.tick();

        assertEquals(Status.FAILED, puzzle.tick());
    }

    @Test
    void onceSolvedTheTimeNoLongerCounts() {
        puzzle.enter(Direction.UP);
        puzzle.enter(Direction.LEFT);

        for (int i = 0; i < 10; i++) {
            puzzle.tick();
        }

        assertEquals(Status.SOLVED, puzzle.status());
    }

    @Test
    void aRandomOneHasTheLengthAskedFor() {
        assertEquals(5, HackPuzzle.random(5, 60, new Random(1)).code().size());
    }

    @Test
    void rejectsWrongNumbers() {
        List<Direction> code = List.of(Direction.UP);
        List<Direction> none = List.of();

        assertThrows(IllegalArgumentException.class, () -> new HackPuzzle(none, 60));
        assertThrows(IllegalArgumentException.class, () -> new HackPuzzle(code, 0));
    }
}
