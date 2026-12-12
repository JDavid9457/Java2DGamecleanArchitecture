package domain.model.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class WindowSizeTest {

    @Test
    void theDefaultIsTheRealSizeOfTheGame() {
        // 20 x 12 tiles of 48 pixels
        assertEquals(960, WindowSize.DEFAULT.width());
        assertEquals(576, WindowSize.DEFAULT.height());
    }

    @Test
    void everySizeKeepsTheShapeOfTheGameScreen() {
        for (WindowSize size : WindowSize.values()) {
            assertEquals(20 * size.height(), 12 * size.width(), size.label());
        }
    }

    @Test
    void stepsGoToTheNextSizesAndStopAtTheEnds() {
        assertEquals(WindowSize.LARGE, WindowSize.NORMAL.step(1));
        assertEquals(WindowSize.SMALL, WindowSize.NORMAL.step(-1));
        assertEquals(WindowSize.HUGE, WindowSize.HUGE.step(1));
        assertEquals(WindowSize.TINY, WindowSize.TINY.step(-10));
    }

    @Test
    void theSavedCodeIsReadBack() {
        for (WindowSize size : WindowSize.values()) {
            assertEquals(size, WindowSize.parse(size.code()));
        }
        assertEquals("960x576", WindowSize.NORMAL.code());
        assertEquals("960 x 576", WindowSize.NORMAL.label());
    }

    @Test
    void anUnknownCodeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> WindowSize.parse("100x100"));
        assertThrows(NullPointerException.class, () -> WindowSize.parse(null));
    }
}
