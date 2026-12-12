package domain.usecase.settings;

import java.util.Objects;

import domain.model.game.GameSettings;
import domain.model.game.WindowSize;
import domain.model.gateways.AudioPort;
import domain.model.gateways.ConfigRepository;
import domain.model.gateways.DisplayPort;
import domain.usecase.SettingsPorts;

/**
 * Full screen, window size and volumes: loaded at start, saved every time
 * they change. Screen changes are applied to the window right away.
 */
public class SettingsUseCase {

    private final ConfigRepository repository;
    private final DisplayPort display;
    private final AudioPort audio;
    private boolean fullScreen;
    private WindowSize windowSize = WindowSize.DEFAULT;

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
        audio.setVolumes(settings.musicVolume(), settings.soundEffectVolume());
    }

    /** Shows the window as the settings say: full screen or the chosen size. */
    public void applyDisplay() {
        display.show(fullScreen, windowSize);
    }

    public void save() {
        repository.save(new GameSettings(fullScreen, windowSize, audio.getMusicVolume(), audio.getSoundEffectVolume()));
    }

    public boolean fullScreen() {
        return fullScreen;
    }

    public WindowSize windowSize() {
        return windowSize;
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
