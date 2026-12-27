package domain.usecase.settings;

import java.util.Objects;

import domain.model.game.GameSettings;
import domain.model.game.Volume;
import domain.model.game.WindowSize;
import domain.model.gateways.AudioPort;
import domain.model.gateways.ConfigRepository;
import domain.model.gateways.DisplayPort;
import domain.usecase.ports.SettingsPorts;

/**
 * Full screen, window size and volumes: loaded at start, saved every time
 * they change. Changes are applied right away: the screen to the window,
 * the volumes to the audio.
 */
public class SettingsUseCase {

    private final ConfigRepository repository;
    private final DisplayPort display;
    private final AudioPort audio;
    private boolean fullScreen;
    private WindowSize windowSize = WindowSize.DEFAULT;
    private Volume musicVolume = Volume.DEFAULT;
    private Volume soundEffectVolume = Volume.DEFAULT;

    /**
     * @throws NullPointerException if an argument is null
     */
    public SettingsUseCase(SettingsPorts ports, AudioPort audio) {
        Objects.requireNonNull(ports, "ports");
        this.repository = ports.saved();
        this.display = ports.display();
        this.audio = Objects.requireNonNull(audio, "audio");
    }

    /** Reads the saved settings and applies the volumes (the screen is applied by {@link #applyDisplay()}). */
    public void load() {
        GameSettings settings = repository.load();
        fullScreen = settings.fullScreen();
        windowSize = settings.windowSize();
        musicVolume = settings.musicVolume();
        soundEffectVolume = settings.soundEffectVolume();
        audio.setMusicVolume(musicVolume);
        audio.setSoundEffectVolume(soundEffectVolume);
    }

    /** Shows the window as the settings say: full screen or the chosen size. */
    public void applyDisplay() {
        display.show(fullScreen, windowSize);
    }

    public void save() {
        repository.save(new GameSettings(fullScreen, windowSize, musicVolume, soundEffectVolume));
    }

    public boolean fullScreen() {
        return fullScreen;
    }

    public WindowSize windowSize() {
        return windowSize;
    }

    public Volume musicVolume() {
        return musicVolume;
    }

    public Volume soundEffectVolume() {
        return soundEffectVolume;
    }

    /**
     * Makes the music some steps louder (positive) or quieter (negative),
     * stopping at silent and full; applies it and saves it.
     *
     * @return true if the volume changed, false if it was already at the limit
     */
    public boolean changeMusicVolume(int steps) {
        Volume newVolume = musicVolume.step(steps);
        if (newVolume.equals(musicVolume)) {
            return false;
        }
        musicVolume = newVolume;
        audio.setMusicVolume(musicVolume);
        save();
        return true;
    }

    /**
     * Makes the sound effects some steps louder (positive) or quieter
     * (negative), stopping at silent and full; applies it and saves it.
     *
     * @return true if the volume changed, false if it was already at the limit
     */
    public boolean changeSoundEffectVolume(int steps) {
        Volume newVolume = soundEffectVolume.step(steps);
        if (newVolume.equals(soundEffectVolume)) {
            return false;
        }
        soundEffectVolume = newVolume;
        audio.setSoundEffectVolume(soundEffectVolume);
        save();
        return true;
    }

    /** Switches full screen on or off, applies it and saves it. */
    public void toggleFullScreen() {
        fullScreen = !fullScreen;
        applyAndSave();
    }

    /**
     * Makes the window some steps bigger (positive) or smaller (negative),
     * stopping at the smallest and biggest size; applies it and saves it.
     *
     * @return true if the size changed, false if it was already at the limit
     */
    public boolean changeWindowSize(int steps) {
        WindowSize newSize = windowSize.step(steps);
        if (newSize == windowSize) {
            return false;
        }
        windowSize = newSize;
        applyAndSave();
        return true;
    }

    private void applyAndSave() {
        applyDisplay();
        save();
    }
}
