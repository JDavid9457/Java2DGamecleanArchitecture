package domain.model.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TimedEffectTest {

    private final TimedEffect effect = new TimedEffect();

    @Test
    void itLastsItsFramesThenWearsOff() {
        effect.start(4);
        effect.tick();
        effect.tick();
        assertTrue(effect.isActive());
        assertEquals(0.5, effect.left());

        effect.tick();
        effect.tick();
        assertFalse(effect.isActive());
    }

    @Test
    void startingAgainStartsTheTimeOver() {
        effect.start(4);
        effect.tick();
        effect.start(4);

        assertEquals(1.0, effect.left());
    }

    @Test
    void stopEndsItAtOnce() {
        effect.start(4);
        effect.stop();

        assertFalse(effect.isActive());
    }

    @Test
    void contractRejectsNoTime() {
        assertThrows(IllegalArgumentException.class, () -> effect.start(0));
    }
}
