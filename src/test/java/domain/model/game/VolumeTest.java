package domain.model.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VolumeTest {

    @Test
    void levelsFromMinToMaxAreValid() {
        assertEquals(Volume.MIN, new Volume(Volume.MIN).level());
        assertEquals(Volume.MAX, new Volume(Volume.MAX).level());
    }

    @Test
    void levelsOutsideTheRangeAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Volume(Volume.MIN - 1));
        assertThrows(IllegalArgumentException.class, () -> new Volume(Volume.MAX + 1));
    }

    @Test
    void stepMovesUpAndDown() {
        assertEquals(new Volume(5), new Volume(4).step(1));
        assertEquals(new Volume(2), new Volume(4).step(-2));
    }

    @Test
    void stepStopsAtTheLimitsAndKeepsTheSameVolume() {
        Volume silent = new Volume(Volume.MIN);
        Volume full = new Volume(Volume.MAX);

        assertSame(silent, silent.step(-1));
        assertSame(full, full.step(1));
        assertEquals(full, silent.step(Integer.MAX_VALUE));
    }

    @Test
    void onlyTheMinimumIsMuted() {
        assertTrue(new Volume(0).isMuted());
        assertFalse(new Volume(1).isMuted());
    }

    @Test
    void fractionGoesFromZeroToOne() {
        assertEquals(0.0, new Volume(Volume.MIN).fraction());
        assertEquals(0.5, new Volume(Volume.MAX / 2).fraction());
        assertEquals(1.0, new Volume(Volume.MAX).fraction());
    }
}
