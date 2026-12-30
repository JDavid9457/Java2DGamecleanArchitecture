package domain.model.hack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import domain.model.geometry.Direction;

class CommandPuzzleTest {

    @Test
    void matchingTheWholeSequenceSolvesIt() {
        CommandPuzzle puzzle = new CommandPuzzle(4, 2, new Random(7));

        for (Direction command : puzzle.sequence()) {
            puzzle.enter(command);
        }

        assertEquals(PuzzleStatus.SOLVED, puzzle.status());
        assertEquals(4, puzzle.entered());
        assertFalse(puzzle.lastWasMistake());
    }

    @Test
    void wrongCommandsConsumeForgivenMistakesUntilFailure() {
        CommandPuzzle puzzle = new CommandPuzzle(4, 1, new Random(7));
        Direction wrong = puzzle.sequence().get(0).opposite();

        assertEquals(PuzzleStatus.RUNNING, puzzle.enter(wrong));
        assertTrue(puzzle.lastWasMistake());
        assertEquals(0, puzzle.mistakesLeft());
        assertEquals(0, puzzle.entered());

        assertEquals(PuzzleStatus.FAILED, puzzle.enter(wrong));
    }
}
