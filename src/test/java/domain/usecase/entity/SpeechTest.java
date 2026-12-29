package domain.usecase.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Random;

import org.junit.jupiter.api.Test;

/** A line shows for a while; remarks wait for some quiet. */
class SpeechTest {

    private final Speech speech = new Speech();

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            speech.tick();
        }
    }

    @Test
    void aLineShowsForAWhileThenGoes() {
        speech.say("Halt!");
        frames(Speech.SHOW_FRAMES - 1);
        Optional<String> stillThere = speech.line();
        frames(1);

        assertEquals(Optional.of("Halt!"), stillThere);
        assertEquals(Optional.empty(), speech.line());
    }

    @Test
    void aRemarkWaitsUntilItHasBeenQuiet() {
        List<String> lines = List.of("Brains...");
        Random random = new Random(1);

        boolean first = speech.remark(lines, random);
        frames(Speech.SHOW_FRAMES);
        boolean tooSoon = speech.remark(lines, random);
        frames(Speech.QUIET_FRAMES);
        boolean later = speech.remark(lines, random);

        assertTrue(first);
        assertFalse(tooSoon);
        assertTrue(later);
    }

    @Test
    void withNothingToSayItStaysQuiet() {
        assertFalse(speech.remark(List.of(), new Random(1)));
        assertEquals(Optional.empty(), speech.line());
    }

    @Test
    void aLineNeedsWords() {
        assertThrows(IllegalArgumentException.class, () -> speech.say(" "));
    }
}
