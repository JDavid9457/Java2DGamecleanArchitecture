package domain.model.game;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class GameSettingsTest {

    @Test
    void anyWindowSizeAndVolumesAreValid() {
        assertDoesNotThrow(() -> new GameSettings(true, WindowSize.HUGE, new Volume(0), new Volume(Volume.MAX)));
    }

    @Test
    void theWindowSizeAndTheVolumesAreRequired() {
        Volume volume = Volume.DEFAULT;
        assertThrows(NullPointerException.class, () -> new GameSettings(false, null, volume, volume));
        assertThrows(NullPointerException.class, () -> new GameSettings(false, WindowSize.DEFAULT, null, volume));
        assertThrows(NullPointerException.class, () -> new GameSettings(false, WindowSize.DEFAULT, volume, null));
    }

    @Test
    void mapIndexMatchesTheOriginalNumbering() {
        assertEquals(GameMap.WORLD, GameMap.byIndex(0));
        assertEquals(GameMap.INTERIOR, GameMap.byIndex(1));
        assertThrows(IllegalArgumentException.class, () -> GameMap.byIndex(GameMap.values().length));
    }
}
