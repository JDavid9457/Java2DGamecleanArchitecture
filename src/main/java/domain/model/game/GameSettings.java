package domain.model.game;

import java.util.Objects;

import domain.model.text.Language;

/**
 * Options the player can change and that are kept between sessions. Immutable.
 *
 * @param fullScreen true to show the game in full screen
 * @param windowSize size of the window when not in full screen, not null
 * @param volumes    how loud the music and the sound effects are, not null
 * @param language   the one everything is read in, not null
 */
public record GameSettings(boolean fullScreen, WindowSize windowSize, Volumes volumes, Language language) {

    /** Settings used the first time the game runs, or if the saved ones cannot be read. */
    public static final GameSettings DEFAULTS = new GameSettings(false, WindowSize.DEFAULT, Volumes.DEFAULT, Language.DEFAULT);

    /**
     * @throws NullPointerException if windowSize, volumes or language is null
     */
    public GameSettings {
        Objects.requireNonNull(windowSize, "windowSize");
        Objects.requireNonNull(volumes, "volumes");
        Objects.requireNonNull(language, "language");
    }
}
