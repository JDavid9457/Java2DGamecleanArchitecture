package infrastructure.entrypoints.keyboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Canvas;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;

import domain.model.game.GameAction;
import org.junit.jupiter.api.Test;

/** Keys turn into game actions. */
class KeyHandlerTest {

    private final KeyHandler keys = new KeyHandler();

    private void press(int keyCode) {
        keys.keyPressed(new KeyEvent(new Canvas(), KeyEvent.KEY_PRESSED, 0, 0, keyCode, KeyEvent.CHAR_UNDEFINED));
    }

    @Test
    void theYKeyStartsOrStopsTheRain() {
        press(KeyEvent.VK_Y);

        assertEquals(GameAction.TOGGLE_RAIN, keys.pollPressed());
    }

    @Test
    void leavingTheWindowReleasesTheKeys() {
        press(KeyEvent.VK_W);
        assertTrue(keys.isHeld(GameAction.UP));

        keys.focusLost(new FocusEvent(new Canvas(), FocusEvent.FOCUS_LOST));

        assertFalse(keys.isHeld(GameAction.UP));
    }

    @Test
    void theTKeyMovesTheClockOn() {
        press(KeyEvent.VK_T);

        assertEquals(GameAction.ADVANCE_TIME, keys.pollPressed());
    }

    @Test
    void theMKeyTogglesTheExploredMap() {
        press(KeyEvent.VK_M);

        assertEquals(GameAction.MAP, keys.pollPressed());
    }
}
