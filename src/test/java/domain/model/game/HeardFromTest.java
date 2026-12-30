package domain.model.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** How loud something is heard depends on how far it is. */
class HeardFromTest {

    @Test
    void closeItIsHeardAtFullStrength() {
        assertEquals(Volume.MAX, Volume.heardFrom(0).level());
        assertEquals(Volume.MAX, Volume.heardFrom(Volume.FULL_TILES).level());
    }

    @Test
    void theFartherTheQuieter() {
        int half = Volume.heardFrom((Volume.FULL_TILES + Volume.SILENT_TILES) / 2).level();

        assertEquals(Volume.MAX / 2, half);
        assertTrue(Volume.heardFrom(8).level() > half);
    }

    @Test
    void farAwayNothingIsHeard() {
        assertTrue(Volume.heardFrom(Volume.SILENT_TILES).isMuted());
        assertTrue(Volume.heardFrom(500).isMuted());
    }
}
