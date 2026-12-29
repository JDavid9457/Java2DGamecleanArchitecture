package domain.model.hack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import domain.usecase.text.GameText;

/** Guessing the password with the letters that are in their place. */
class PasswordPuzzleTest {

    private static final int WORDS = 8;

    private final PasswordPuzzle puzzle = new PasswordPuzzle(GameText.PASSWORDS.lines(), WORDS, 2, new Random(4));

    private int password() {
        int letters = puzzle.words().get(0).length();
        return IntStream.range(0, WORDS).filter(i -> puzzle.matches(i) == letters).findFirst().orElseThrow();
    }

    private int wrong(int which) {
        return IntStream.range(0, WORDS).filter(i -> i != password()).skip(which).findFirst().orElseThrow();
    }

    @Test
    void itShowsDifferentWordsAndOnlyOneIsThePassword() {
        assertEquals(WORDS, new HashSet<>(puzzle.words()).size());
        assertEquals(1, IntStream.range(0, WORDS).filter(i -> puzzle.matches(i) == 5).count());
    }

    @Test
    void theRightWordSolvesIt() {
        assertEquals(PuzzleStatus.SOLVED, puzzle.guess(password()));
    }

    @Test
    void theThirdMistakeFails() {
        assertEquals(PuzzleStatus.RUNNING, puzzle.guess(wrong(0)));
        assertEquals(PuzzleStatus.RUNNING, puzzle.guess(wrong(1)));
        assertEquals(0, puzzle.mistakesLeft());

        assertEquals(PuzzleStatus.FAILED, puzzle.guess(wrong(2)));
        assertEquals(PuzzleStatus.FAILED, puzzle.guess(password()));
    }

    @Test
    void tryingTheSameWordAgainCostsNothing() {
        puzzle.guess(wrong(0));
        puzzle.guess(wrong(0));

        assertTrue(puzzle.isTried(wrong(0)));
        assertEquals(1, puzzle.mistakesLeft());
    }

    @Test
    void theWordsMustBeEquallyLong() {
        List<String> uneven = List.of("ROBOT", "KEY");
        Random random = new Random();

        assertThrows(IllegalArgumentException.class, () -> new PasswordPuzzle(uneven, 2, 1, random));
    }
}
