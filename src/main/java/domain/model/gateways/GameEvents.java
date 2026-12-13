package domain.model.gateways;

import domain.model.game.SoundId;

/**
 * What the game world tells the player. Entities and map events report what
 * happened through this contract; how it is shown or heard (screens, audio)
 * is decided by the implementation, so the world never touches the UI.
 */
public interface GameEvents {

    /**
     * A short message that appears for a few seconds while playing
     * ("You got a Key!", "3 damage!").
     *
     * @param text what to show, not null
     * @throws NullPointerException if text is null
     */
    void showMessage(String text);

    /**
     * Opens the dialogue box and pauses the game until the player closes it.
     *
     * @param text what to show; may contain "\n" for new lines; not null
     * @throws NullPointerException if text is null
     */
    void showDialogue(String text);

    /**
     * Opens the dialogue box with a short notice ("Checkpoint saved.") that
     * closes by itself after a moment, so the player goes on playing; Enter
     * closes it sooner.
     *
     * @param text what to show, not null
     * @throws NullPointerException if text is null
     */
    void showNotice(String text);

    /**
     * Plays a short sound once.
     *
     * @param sound the sound, not null
     * @throws NullPointerException if sound is null
     */
    void playSound(SoundId sound);

    /** The player has no life left: the game is over. */
    void gameOver();

    /** Opens the trade screen with the merchant the player is talking to. */
    void openTrade();

    /** Asks the player whether to save the game (they are at a save point). */
    void openSaveMenu();
}
