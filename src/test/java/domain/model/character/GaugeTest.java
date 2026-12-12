package domain.model.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GaugeTest {

    private final Gauge life = new Gauge(6);

    @Test
    void startsFull() {
        assertEquals(6, life.current());
        assertEquals(6, life.max());
    }

    @Test
    void drainNeverGoesBelowZero() {
        life.drain(4);
        assertEquals(2, life.current());
        life.drain(10);
        assertEquals(0, life.current());
        assertTrue(life.isEmpty());
    }

    @Test
    void restoreNeverGoesAboveTheMaximum() {
        life.drain(5);
        life.restore(2);
        assertEquals(3, life.current());
        life.restore(100);
        assertEquals(6, life.current());
    }

    @Test
    void refillGoesBackToTheMaximum() {
        life.drain(5);
        life.refill();
        assertEquals(6, life.current());
    }

    @Test
    void raisingTheMaximumKeepsTheCurrentValue() {
        life.drain(1);
        life.changeMax(8);
        assertEquals(5, life.current());
        assertEquals(8, life.max());
    }

    @Test
    void loweringTheMaximumLowersTheCurrentValue() {
        life.changeMax(4);
        assertEquals(4, life.current());
    }

    @Test
    void resetToSetsTheMaximumAndFills() {
        life.drain(6);
        life.resetTo(3);
        assertEquals(3, life.current());
        assertEquals(3, life.max());
    }

    @Test
    void hasAtLeastComparesWithTheCurrentValue() {
        life.drain(2);
        assertTrue(life.hasAtLeast(4));
        assertFalse(life.hasAtLeast(5));
    }

    @Test
    void negativeAmountsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Gauge(-1));
        assertThrows(IllegalArgumentException.class, () -> life.drain(-1));
        assertThrows(IllegalArgumentException.class, () -> life.restore(-1));
        assertThrows(IllegalArgumentException.class, () -> life.changeMax(-1));
        assertThrows(IllegalArgumentException.class, () -> life.hasAtLeast(-1));
    }
}
