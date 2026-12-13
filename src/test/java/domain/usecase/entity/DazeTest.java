package domain.usecase.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DazeTest {

    private final Daze daze = new Daze();

    @Test
    void knockedOutUntilTheTimeIsUp() {
        daze.knockOut(2);
        assertEquals(Daze.Kind.KNOCKED_OUT, daze.kind());

        daze.tick();
        assertTrue(daze.isDazed());
        daze.tick();
        assertFalse(daze.isDazed());
        assertEquals(Daze.Kind.NONE, daze.kind());
    }

    @Test
    void aNewDazeReplacesTheOldOne() {
        daze.knockOut(100);
        daze.makeDizzy(5);

        assertEquals(Daze.Kind.DIZZY, daze.kind());
    }

    @Test
    void zeroFramesWakesItUp() {
        daze.makeDizzy(10);
        daze.knockOut(0);

        assertFalse(daze.isDazed());
    }

    @Test
    void contractRejectsNegativeFrames() {
        assertThrows(IllegalArgumentException.class, () -> daze.knockOut(-1));
        assertThrows(IllegalArgumentException.class, () -> daze.makeDizzy(-1));
    }
}
