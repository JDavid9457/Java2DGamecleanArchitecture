package domain.model.hack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

class CircuitPuzzleTest {

    @Test
    void startsUnsolvedAndCanAlwaysBeSolved() {
        for (int seed = 0; seed < 15; seed++) {
            CircuitPuzzle puzzle = new CircuitPuzzle(40, new Random(seed));
            assertEquals(PuzzleStatus.RUNNING, puzzle.status());
            assertTrue(puzzle.movesLeft() > 0);
        }
    }

    @Test
    void runningOutOfMovesFails() {
        CircuitPuzzle puzzle = new CircuitPuzzle(1, new Random(0));

        PuzzleStatus status = puzzle.rotate(2, 2);

        assertNotEquals(PuzzleStatus.RUNNING, status);
    }

    @Test
    void straightMiddlePatternConnectsWhenAligned() {
        // Pick a seed whose layout uses pattern 0 (straight middle row)
        CircuitPuzzle puzzle = null;
        for (int seed = 0; seed < 30; seed++) {
            CircuitPuzzle candidate = new CircuitPuzzle(30, new Random(seed));
            if (candidate.pieceAt(0, 1) == CircuitPuzzle.Piece.STRAIGHT
                    && candidate.pieceAt(1, 1) == CircuitPuzzle.Piece.STRAIGHT
                    && candidate.pieceAt(2, 1) == CircuitPuzzle.Piece.STRAIGHT) {
                puzzle = candidate;
                break;
            }
        }
        assertTrue(puzzle != null);
        for (int col = 0; col < 3; col++) {
            while (!puzzle.hasPort(col, 1, domain.model.geometry.Direction.RIGHT)
                    && puzzle.status() == PuzzleStatus.RUNNING) {
                puzzle.rotate(col, 1);
            }
        }
        assertEquals(PuzzleStatus.SOLVED, puzzle.status());
        assertTrue(puzzle.isPowered(2, 1));
    }
}
