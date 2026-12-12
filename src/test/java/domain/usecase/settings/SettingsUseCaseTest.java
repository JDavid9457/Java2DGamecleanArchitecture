package domain.usecase.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameSettings;
import domain.model.game.SoundId;
import domain.model.game.WindowSize;
import domain.model.gateways.AudioPort;
import domain.model.gateways.ConfigRepository;
import domain.model.gateways.DisplayPort;
import domain.usecase.SettingsPorts;
import org.junit.jupiter.api.Test;

class SettingsUseCaseTest {

    private GameSettings stored = new GameSettings(false, WindowSize.NORMAL, 2, 4);
    private int music;
    private int effects;
    private boolean shownFullScreen;
    private WindowSize shownSize;
    private int shows;

    private final DisplayPort display = (fullScreen, windowSize) -> {
        shownFullScreen = fullScreen;
        shownSize = windowSize;
        shows++;
    };

    private final ConfigRepository repository = new ConfigRepository() {
        @Override
        public GameSettings load() {
            return stored;
        }

        @Override
        public void save(GameSettings settings) {
            stored = settings;
        }
    };

    private final AudioPort audio = new AudioPort() {
        @Override
        public void playMusic(SoundId song) {
            // Not used
        }

        @Override
        public void stopMusic() {
            // Not used
        }

        @Override
        public void playSoundEffect(SoundId effect) {
            // Not used
        }

        @Override
        public int getMusicVolume() {
            return music;
        }

        @Override
        public int getSoundEffectVolume() {
            return effects;
        }

        @Override
        public boolean changeMusicVolume(int delta) {
            return false;
        }

        @Override
        public boolean changeSoundEffectVolume(int delta) {
            return false;
        }

        @Override
        public void setVolumes(int musicVolume, int soundEffectVolume) {
            music = musicVolume;
            effects = soundEffectVolume;
        }
    };

    private final SettingsUseCase settings = new SettingsUseCase(new SettingsPorts(repository, display), audio);

    @Test
    void loadSetsTheVolumesButDoesNotTouchTheWindowYet() {
        stored = new GameSettings(true, WindowSize.SMALL, 2, 4);

        settings.load();

        assertTrue(settings.fullScreen());
        assertEquals(WindowSize.SMALL, settings.windowSize());
        assertEquals(2, music);
        assertEquals(4, effects);
        assertEquals(0, shows);
    }

    @Test
    void applyDisplayShowsTheWindowAsSaved() {
        stored = new GameSettings(true, WindowSize.SMALL, 2, 4);
        settings.load();

        settings.applyDisplay();

        assertTrue(shownFullScreen);
        assertEquals(WindowSize.SMALL, shownSize);
    }

    @Test
    void togglingFullScreenAppliesAndSavesIt() {
        settings.load();

        settings.toggleFullScreen();

        assertTrue(settings.fullScreen());
        assertTrue(shownFullScreen);
        assertEquals(new GameSettings(true, WindowSize.NORMAL, 2, 4), stored);
    }

    @Test
    void changingTheWindowSizeAppliesAndSavesIt() {
        settings.load();

        assertTrue(settings.changeWindowSize(-1));

        assertEquals(WindowSize.SMALL, shownSize);
        assertFalse(shownFullScreen);
        assertEquals(new GameSettings(false, WindowSize.SMALL, 2, 4), stored);
    }

    @Test
    void atTheBiggestSizeNothingChanges() {
        stored = new GameSettings(false, WindowSize.HUGE, 2, 4);
        settings.load();

        assertFalse(settings.changeWindowSize(1));

        assertEquals(0, shows);
        assertEquals(WindowSize.HUGE, settings.windowSize());
    }
}
