package domain.model.game;

import java.util.Objects;

/**
 * Options the player can change and that are kept between sessions. Immutable.
 *
 * @param fullScreen        true to show the game in full screen
 * @param windowSize        size of the window when not in full screen, not null
 * @param musicVolume       music volume, not null
 * @param soundEffectVolume sound effect volume, not null
 */
public record GameSettings(boolean fullScreen, WindowSize windowSize, Volume musicVolume, Volume soundEffectVolume) {

    /** Settings used the first time the game runs, or if the saved ones cannot be read. */
    public static final GameSettings DEFAULTS = new GameSettings(false, WindowSize.DEFAULT, Volume.DEFAULT, Volume.DEFAULT);

    /**
     * @throws NullPointerException if windowSize or a volume is null
     */
    public GameSettings {
        Objects.requireNonNull(windowSize, "windowSize");
        Objects.requireNonNull(musicVolume, "musicVolume");
        Objects.requireNonNull(soundEffectVolume, "soundEffectVolume");
    }
}
