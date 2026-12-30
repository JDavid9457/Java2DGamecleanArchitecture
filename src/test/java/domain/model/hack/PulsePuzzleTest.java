package domain.model.hack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import domain.model.hack.PulseWave.Dial;

class PulsePuzzleTest {

    private static final int FRAMES = 100;

    private final PulsePuzzle pulse = new PulsePuzzle(new PulsePuzzle.Rules(3, 2, FRAMES), new Random(1));

    private void copyTheTarget() {
        for (Dial dial : Dial.values()) {
            pulse.tune(dial, pulse.target().at(dial));
        }
    }

    @Test
    void lockingEverySignalSolvesIt() {
        for (int i = 0; i < 3; i++) {
            assertEquals(PuzzleStatus.RUNNING, pulse.status());
            assertFalse(pulse.isAlike(), "a new target always needs tuning");
            copyTheTarget();
            assertEquals(100, pulse.match());
            pulse.lock();
        }

        assertEquals(PuzzleStatus.SOLVED, pulse.status());
        assertEquals(3, pulse.locked());
        assertEquals(0, pulse.mistakes());
    }

    @Test
    void lockingASignalThatIsNotAlikeIsAMistakeAndTheTargetStays() {
        PulseWave target = pulse.target();

        assertEquals(PuzzleStatus.RUNNING, pulse.lock());
        assertEquals(1, pulse.mistakes());
        assertEquals(target, pulse.target());

        assertEquals(PuzzleStatus.FAILED, pulse.lock());
        copyTheTarget();
        assertEquals(PuzzleStatus.FAILED, pulse.lock());
        assertEquals(0, pulse.locked());
    }

    @Test
    void itDoesNotHaveToBeExact() {
        copyTheTarget();
        int frequency = pulse.target().frequency();
        int nearly = 2 * (100 - PulsePuzzle.MATCH_NEEDED);
        int way = frequency > 50 ? -1 : 1;

        pulse.tune(Dial.FREQUENCY, frequency + way * nearly);
        assertTrue(pulse.isAlike());

        pulse.tune(Dial.FREQUENCY, frequency + way * (nearly + 2));
        assertFalse(pulse.isAlike());
    }

    @Test
    void theTimeRunsOut() {
        assertEquals(1, pulse.timeLeft());
        for (int i = 0; i < FRAMES; i++) {
            assertEquals(PuzzleStatus.RUNNING, pulse.status());
            pulse.tick();
        }

        assertEquals(PuzzleStatus.FAILED, pulse.status());
        pulse.tick();
        assertEquals(0, pulse.timeLeft());
    }

    @Test
    void theDialsStopAtTheirEnds() {
        pulse.tune(Dial.AMPLITUDE, 140);
        pulse.tune(Dial.FREQUENCY, -3);

        assertEquals(new PulseWave(0, 100), pulse.yours());
        assertNotEquals(100, pulse.match());
    }

    @Test
    void whatMakesNoSenseIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PulseWave(101, 5));
        assertThrows(IllegalArgumentException.class, () -> new PulseWave(5, -1));
        assertThrows(IllegalArgumentException.class, () -> new PulsePuzzle.Rules(0, 1, 1));
    }
}
