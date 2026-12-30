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
class SpeechUseCaseTest {

    private final SpeechUseCase speechUseCase = new SpeechUseCase();

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            speechUseCase.tick();
        }
    }

    @Test
    void aLineShowsForAWhileThenGoes() {
        speechUseCase.say("Halt!");
        frames(SpeechUseCase.SHOW_FRAMES - 1);
        Optional<String> stillThere = speechUseCase.line();
        frames(1);

        assertEquals(Optional.of("Halt!"), stillThere);
        assertEquals(Optional.empty(), speechUseCase.line());
    }

    @Test
    void aRemarkWaitsUntilItHasBeenQuiet() {
        List<String> lines = List.of("Brains...");
        Random random = new Random(1);

        boolean first = speechUseCase.remark(lines, random);
        frames(SpeechUseCase.SHOW_FRAMES);
        boolean tooSoon = speechUseCase.remark(lines, random);
        frames(SpeechUseCase.QUIET_FRAMES);
        boolean later = speechUseCase.remark(lines, random);

        assertTrue(first);
        assertFalse(tooSoon);
        assertTrue(later);
    }

    @Test
    void withNothingToSayItStaysQuiet() {
        assertFalse(speechUseCase.remark(List.of(), new Random(1)));
        assertEquals(Optional.empty(), speechUseCase.line());
    }

    @Test
    void aLineNeedsWords() {
        assertThrows(IllegalArgumentException.class, () -> speechUseCase.say(" "));
    }
}
