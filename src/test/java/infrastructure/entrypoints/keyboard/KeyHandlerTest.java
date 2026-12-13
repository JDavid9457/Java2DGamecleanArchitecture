package infrastructure.entrypoints.keyboard;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Canvas;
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
    void theTKeyMovesTheClockOn() {
        press(KeyEvent.VK_T);

        assertEquals(GameAction.ADVANCE_TIME, keys.pollPressed());
    }
}
