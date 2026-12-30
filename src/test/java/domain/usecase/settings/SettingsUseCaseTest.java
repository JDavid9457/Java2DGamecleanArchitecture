package domain.usecase.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameSettings;
import domain.model.game.SoundId;
import domain.model.game.Volume;
import domain.model.game.Volumes;
import domain.model.game.WindowSize;
import domain.model.game.gateway.AudioPort;
import domain.model.game.gateway.ConfigRepository;
import domain.model.game.gateway.DisplayPort;
import domain.model.text.Language;
import domain.model.ports.SettingsPorts;
import org.junit.jupiter.api.Test;

import infrastructure.drivenadapters.text.ResourceTextRepository;

class SettingsUseCaseTest {

    private GameSettings stored = new GameSettings(false, WindowSize.NORMAL, new Volumes(new Volume(2), new Volume(4)), Language.ENGLISH);
    private Volume music;
    private Volume effects;
    private boolean shownFullScreen;
    private WindowSize shownSize;
    private int shows;
    private int saves;

    private final DisplayPort display = new DisplayPort() {
        @Override
        public void rename(String title) {
            // The title is checked with the menu
        }

        @Override
        public void show(boolean fullScreen, WindowSize windowSize) {
            shownFullScreen = fullScreen;
            shownSize = windowSize;
            shows++;
        }

        @Override
        public void close() {
            // Not used by these tests
        }
    };

    private final ConfigRepository repository = new ConfigRepository() {
        @Override
        public GameSettings load() {
            return stored;
        }

        @Override
        public void save(GameSettings settings) {
            stored = settings;
            saves++;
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
        public void playSoundEffect(SoundId effect, Volume loudness) {
            // Not used
        }

        @Override
        public void setMusicVolume(Volume volume) {
            music = volume;
        }

        @Override
        public void setSoundEffectVolume(Volume volume) {
            effects = volume;
        }
    };

    private final SettingsUseCase settings = new SettingsUseCase(new SettingsPorts(repository, display, new ResourceTextRepository()), audio);

    @Test
    void loadSetsTheVolumesButDoesNotTouchTheWindowYet() {
        stored = new GameSettings(true, WindowSize.SMALL, new Volumes(new Volume(2), new Volume(4)), Language.ENGLISH);

        settings.load();

        assertTrue(settings.fullScreen());
        assertEquals(WindowSize.SMALL, settings.windowSize());
        assertEquals(new Volume(2), music);
        assertEquals(new Volume(4), effects);
        assertEquals(0, shows);
    }

    @Test
    void applyDisplayShowsTheWindowAsSaved() {
        stored = new GameSettings(true, WindowSize.SMALL, new Volumes(new Volume(2), new Volume(4)), Language.ENGLISH);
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
        assertEquals(new GameSettings(true, WindowSize.NORMAL, new Volumes(new Volume(2), new Volume(4)), Language.ENGLISH), stored);
    }

    @Test
    void changingTheWindowSizeAppliesAndSavesIt() {
        settings.load();

        assertTrue(settings.changeWindowSize(-1));

        assertEquals(WindowSize.SMALL, shownSize);
        assertFalse(shownFullScreen);
        assertEquals(new GameSettings(false, WindowSize.SMALL, new Volumes(new Volume(2), new Volume(4)), Language.ENGLISH), stored);
    }

    @Test
    void atTheBiggestSizeNothingChanges() {
        stored = new GameSettings(false, WindowSize.HUGE, new Volumes(new Volume(2), new Volume(4)), Language.ENGLISH);
        settings.load();

        assertFalse(settings.changeWindowSize(1));

        assertEquals(0, shows);
        assertEquals(WindowSize.HUGE, settings.windowSize());
    }

    @Test
    void changingTheMusicVolumeAppliesAndSavesIt() {
        settings.load();

        assertTrue(settings.changeMusicVolume(-1));

        assertEquals(new Volume(1), music);
        assertEquals(new Volume(1), settings.musicVolume());
        assertEquals(new GameSettings(false, WindowSize.NORMAL, new Volumes(new Volume(1), new Volume(4)), Language.ENGLISH), stored);
    }

    @Test
    void changingTheSoundEffectVolumeAppliesAndSavesIt() {
        settings.load();

        assertTrue(settings.changeSoundEffectVolume(2));

        assertEquals(new Volume(6), effects);
        assertEquals(new GameSettings(false, WindowSize.NORMAL, new Volumes(new Volume(2), new Volume(6)), Language.ENGLISH), stored);
    }

    @Test
    void atSilentTheVolumeDoesNotGoLowerNorIsSavedAgain() {
        stored = new GameSettings(false, WindowSize.NORMAL, new Volumes(new Volume(0), new Volume(Volume.MAX)), Language.ENGLISH);
        settings.load();

        assertFalse(settings.changeMusicVolume(-1));
        assertFalse(settings.changeSoundEffectVolume(1));

        assertTrue(settings.musicVolume().isMuted());
        assertEquals(0, saves);
    }
}
