package domain.model.hack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import domain.model.hack.SignalPuzzle.Status;

class SignalPuzzleTest {

    private final SignalPuzzle puzzle = new SignalPuzzle(List.of(100, 60), 1, new Random(3));

    private void waitUntilCentered(boolean centered) {
        for (int i = 0; i < 200 && puzzle.isCentered(puzzle.aligned()) != centered; i++) {
            puzzle.tick();
        }
    }

    @Test
    void stoppingEachPieceInTheMiddleSolvesIt() {
        waitUntilCentered(true);
        assertEquals(Status.RUNNING, puzzle.stop());
        assertEquals(1, puzzle.aligned());
        assertEquals(0, puzzle.position(0));

        waitUntilCentered(true);
        assertEquals(Status.SOLVED, puzzle.stop());
        assertEquals(Status.SOLVED, puzzle.stop());
    }

    @Test
    void oneMistakeIsForgivenTheSecondIsNot() {
        waitUntilCentered(false);
        assertEquals(Status.RUNNING, puzzle.stop());
        assertEquals(0, puzzle.mistakesLeft());
        assertEquals(0, puzzle.aligned());

        assertEquals(Status.FAILED, puzzle.stop());
        waitUntilCentered(true);
        assertEquals(Status.FAILED, puzzle.stop());
        assertEquals(0, puzzle.mistakesLeft());
    }

    @Test
    void thePiecesSlideFromOneEndToTheOther() {
        double least = 1;
        double most = -1;
        for (int i = 0; i < 100; i++) {
            double before = puzzle.position(0);
            puzzle.tick();
            assertTrue(Math.abs(puzzle.position(0) - before) <= 0.041, "without jumps");
            least = Math.min(least, puzzle.position(0));
            most = Math.max(most, puzzle.position(0));
        }

        assertEquals(-1, least, 0.05);
        assertEquals(1, most, 0.05);
    }

    @Test
    void contractRejectsNonsense() {
        Random random = new Random(1);
        assertThrows(IllegalArgumentException.class, () -> new SignalPuzzle(List.of(), 1, random));
        assertThrows(IllegalArgumentException.class, () -> new SignalPuzzle(List.of(1), 1, random));
        assertThrows(IllegalArgumentException.class, () -> new SignalPuzzle(List.of(60), -1, random));
    }
}
