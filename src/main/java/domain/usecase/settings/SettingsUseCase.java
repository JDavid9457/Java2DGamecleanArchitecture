package domain.usecase.settings;

import java.util.Objects;

import domain.model.game.GameSettings;
import domain.model.game.Volume;
import domain.model.game.Volumes;
import domain.model.game.WindowSize;
import domain.model.game.gateway.AudioPort;
import domain.model.game.gateway.ConfigRepository;
import domain.model.game.gateway.DisplayPort;
import domain.model.text.gateway.TextRepository;
import domain.model.text.Language;
import domain.model.text.Phrasebook;
import domain.model.ports.SettingsPorts;
import domain.model.text.GameText;

/**
 * Full screen, window size, volumes and language: loaded at start, saved every time
 * they change. Changes are applied right away: the screen to the window,
 * the volumes to the audio, the language to everything that is read.
 */
public class SettingsUseCase {

    private final ConfigRepository repository;
    private final DisplayPort display;
    private final TextRepository texts;
    private final AudioPort audio;
    private boolean fullScreen;
    private WindowSize windowSize = WindowSize.DEFAULT;
    private Volume musicVolume = Volume.DEFAULT;
    private Volume soundEffectVolume = Volume.DEFAULT;
    private Language language = Language.DEFAULT;

    /**
     * @throws NullPointerException if an argument is null
     */
    public SettingsUseCase(SettingsPorts ports, AudioPort audio) {
        Objects.requireNonNull(ports, "ports");
        this.repository = ports.saved();
        this.display = ports.display();
        this.texts = ports.texts();
        this.audio = Objects.requireNonNull(audio, "audio");
    }

    /** Reads the saved settings and applies the language and the volumes (the screen is applied by {@link #applyDisplay()}). */
    public void load() {
        GameSettings settings = repository.load();
        fullScreen = settings.fullScreen();
        windowSize = settings.windowSize();
        musicVolume = settings.volumes().music();
        soundEffectVolume = settings.volumes().effects();
        speak(settings.language());
        audio.setMusicVolume(musicVolume);
        audio.setSoundEffectVolume(soundEffectVolume);
    }

    /** Shows the window as the settings say: full screen or the chosen size. */
    public void applyDisplay() {
        display.show(fullScreen, windowSize);
    }

    public void save() {
        repository.save(new GameSettings(fullScreen, windowSize, new Volumes(musicVolume, soundEffectVolume), language));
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

    public Language language() {
        return language;
    }

    /**
     * Goes on to another language, applies it at once and saves it.
     *
     * @param steps how many places after the one now (positive) or before it (negative)
     */
    public void changeLanguage(int steps) {
        speak(language.step(steps));
        save();
    }

    private void speak(Language spoken) {
        Phrasebook.use(texts.load(spoken));
        language = spoken;
        display.rename(GameText.WINDOW_TITLE.text());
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
