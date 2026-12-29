package domain.model.hack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import domain.model.hack.PasswordTerminal.Entry;
import domain.usecase.text.GameText;

/** The words lost among signs, and the hints that take the wrong ones away. */
class PasswordTerminalTest {

    private static final int WORDS = 8;

    private final Random random = new Random(7);
    private final PasswordTerminal terminal = new PasswordTerminal(
            new PasswordPuzzle(GameText.PASSWORDS.lines(), WORDS, 2, random), random);

    private List<Integer> entries(boolean hints) {
        return IntStream.range(0, terminal.entries().size())
                .filter(i -> terminal.entries().get(i).isHint() == hints).boxed().toList();
    }

    private boolean isPassword(int entry) {
        return terminal.puzzle().matches(terminal.entries().get(entry).word()) == 5;
    }

    @Test
    void everyWordAndHintCanBeReadWhereItSaysItIs() {
        assertEquals(WORDS, entries(false).size());
        assertEquals(PasswordTerminal.HINTS, entries(true).size());
        for (Entry entry : terminal.entries()) {
            String line = terminal.line(entry.column(), entry.row());
            assertEquals(PasswordTerminal.LINE_LENGTH, line.length());
            assertTrue(line.startsWith(entry.text(), entry.offset()), line);
        }
        assertEquals(terminal.entries().size(),
                terminal.entries().stream().map(entry -> entry.column() * 100 + entry.row()).distinct().count());
    }

    @Test
    void aHintTakesAwayAWrongWordForFree() {
        int hint = entries(true).getFirst();

        assertEquals(PuzzleStatus.RUNNING, terminal.choose(hint));

        List<Integer> gone = entries(false).stream().filter(terminal::isUsed).toList();
        assertEquals(1, gone.size());
        assertFalse(isPassword(gone.getFirst()));
        assertEquals(2, terminal.puzzle().mistakesLeft());
        Entry removed = terminal.entries().get(gone.getFirst());
        assertFalse(terminal.line(removed.column(), removed.row()).contains(removed.text()));
    }

    @Test
    void aHintWorksOnlyOnce() {
        int hint = entries(true).getFirst();
        terminal.choose(hint);
        terminal.choose(hint);

        assertEquals(1, entries(false).stream().filter(terminal::isUsed).count());
        assertEquals(List.of(hint), terminal.chosen());
    }

    @Test
    void aWrongWordCostsAMistakeAndCanStillBeRead() {
        int wrong = entries(false).stream().filter(i -> !isPassword(i)).findFirst().orElseThrow();

        assertEquals(PuzzleStatus.RUNNING, terminal.choose(wrong));

        assertEquals(1, terminal.puzzle().mistakesLeft());
        Entry tried = terminal.entries().get(wrong);
        assertTrue(terminal.line(tried.column(), tried.row()).contains(tried.text()));
    }

    @Test
    void thePasswordSolvesIt() {
        int right = entries(false).stream().filter(this::isPassword).findFirst().orElseThrow();

        assertEquals(PuzzleStatus.SOLVED, terminal.choose(right));
    }
}
