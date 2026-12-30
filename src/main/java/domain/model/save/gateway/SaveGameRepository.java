package domain.model.save.gateway;

import java.util.Optional;

import domain.model.save.SaveGame;

/**
 * Contract for keeping saved games between sessions, one per slot. How they
 * are stored (a file per slot, a database...) is an infrastructure detail.
 */
public interface SaveGameRepository {

    /** @return true if the slot has a saved game */
    boolean exists(int slot);

    /**
     * @return the game saved in the slot, or empty if the slot is free
     * @throws domain.model.exceptions.TechnicalException SAVE_DAMAGED if the
     *         saved game was changed by hand or is broken; SAVE_NOT_READ if it
     *         cannot be read
     */
    Optional<SaveGame> load(int slot);

    /**
     * Saves the game in the slot, replacing what it had. If saving fails,
     * the game that was in the slot is kept.
     *
     * @param game what to save, not null
     * @throws NullPointerException if game is null
     * @throws domain.model.exceptions.TechnicalException SAVE_NOT_WRITTEN if it cannot be saved
     */
    void save(int slot, SaveGame game);
}
