package domain.model.save.gateway;

/**
 * Contract for the small picture of the world that the list of saved games
 * shows next to each slot. How it is taken and kept is an infrastructure detail.
 */
public interface SaveThumbnails {

    /**
     * Keeps a picture of the world as it is now as the slot's picture,
     * replacing the old one. It may finish later (in the background), so the
     * game does not stop. If it fails, the slot just has no picture: that is
     * not an error of the game, and nothing is thrown.
     *
     * @param slot &gt;= 1
     */
    void capture(int slot);
}
