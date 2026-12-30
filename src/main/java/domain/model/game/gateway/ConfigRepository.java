package domain.model.game.gateway;

import domain.model.game.GameSettings;

/** Contract for keeping the player's settings between sessions. */
public interface ConfigRepository {

    /**
     * @return the saved settings, or GameSettings.DEFAULTS if nothing was saved
     *         yet or the saved data cannot be read; never null
     */
    GameSettings load();

    /**
     * Saves the settings, replacing the previous ones. A failure to write is
     * reported but does not stop the game.
     *
     * @param settings what to save, not null
     * @throws NullPointerException if settings is null
     */
    void save(GameSettings settings);
}
