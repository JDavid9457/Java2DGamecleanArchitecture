package domain.model.game;

import java.util.Objects;

/**
 * Options the player can change and that are kept between sessions. Immutable.
 *
 * @param fullScreen        true to show the game in full screen
 * @param windowSize        size of the window when not in full screen, not null
 * @param musicVolume       music volume, from 0 (muted) to {@link #MAX_VOLUME}
 * @param soundEffectVolume sound effect volume, from 0 (muted) to {@link #MAX_VOLUME}
 */
public record GameSettings(boolean fullScreen, WindowSize windowSize, int musicVolume, int soundEffectVolume) {

    public static final int MAX_VOLUME = 5;

    /** Settings used the first time the game runs, or if the saved ones cannot be read. */
    public static final GameSettings DEFAULTS = new GameSettings(false, WindowSize.DEFAULT, 3, 3);

    /**
     * @throws NullPointerException     if windowSize is null
     * @throws IllegalArgumentException if a volume is outside 0..MAX_VOLUME
     */
    public GameSettings {
        Objects.requireNonNull(windowSize, "windowSize");
        requireVolume(musicVolume, "musicVolume");
        requireVolume(soundEffectVolume, "soundEffectVolume");
    }

    /** @return true if the value is a valid volume (0..MAX_VOLUME) */
    public static boolean isValidVolume(int volume) {
        return volume >= 0 && volume <= MAX_VOLUME;
    }

    private static void requireVolume(int volume, String name) {
        if (!isValidVolume(volume)) {
            throw new IllegalArgumentException(name + " must be 0.." + MAX_VOLUME + " but was " + volume);
        }
    }
}
