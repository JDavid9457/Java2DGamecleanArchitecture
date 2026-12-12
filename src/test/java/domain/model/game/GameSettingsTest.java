package domain.model.game;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class GameSettingsTest {

    @Test
    void volumesFrom0To5AreValid() {
        assertDoesNotThrow(() -> new GameSettings(true, WindowSize.HUGE, 0, GameSettings.MAX_VOLUME));
    }

    @Test
    void volumesOutsideTheRangeAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new GameSettings(false, WindowSize.DEFAULT, -1, 3));
        assertThrows(IllegalArgumentException.class, () -> new GameSettings(false, WindowSize.DEFAULT, 3, 6));
    }

    @Test
    void theWindowSizeIsRequired() {
        assertThrows(NullPointerException.class, () -> new GameSettings(false, null, 3, 3));
    }

    @Test
    void mapIndexMatchesTheOriginalNumbering() {
        assertEquals(GameMap.WORLD, GameMap.byIndex(0));
        assertEquals(GameMap.INTERIOR, GameMap.byIndex(1));
        assertThrows(IllegalArgumentException.class, () -> GameMap.byIndex(2));
    }
}
