package domain.model.game;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import domain.model.game.Volumes;
import domain.model.text.Language;

class GameSettingsTest {

    @Test
    void anyWindowSizeAndVolumesAreValid() {
        assertDoesNotThrow(() -> new GameSettings(true, WindowSize.HUGE, new Volumes(new Volume(0), new Volume(Volume.MAX)), Language.ENGLISH));
    }

    @Test
    void theWindowSizeAndTheVolumesAreRequired() {
        Volume volume = Volume.DEFAULT;
        assertThrows(NullPointerException.class, () -> new GameSettings(false, null, new Volumes(volume, volume), Language.ENGLISH));
        assertThrows(NullPointerException.class, () -> new GameSettings(false, WindowSize.DEFAULT, new Volumes(null, volume), Language.ENGLISH));
        assertThrows(NullPointerException.class, () -> new GameSettings(false, WindowSize.DEFAULT, new Volumes(volume, null), Language.ENGLISH));
    }

    @Test
    void mapIndexMatchesTheOriginalNumbering() {
        assertEquals(GameMap.WORLD, GameMap.byIndex(0));
        assertEquals(GameMap.INTERIOR, GameMap.byIndex(1));
        assertThrows(IllegalArgumentException.class, () -> GameMap.byIndex(GameMap.values().length));
    }
}
