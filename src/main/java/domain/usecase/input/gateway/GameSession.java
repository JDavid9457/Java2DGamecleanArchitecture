package domain.usecase.input.gateway;

import domain.usecase.save.SaveGameUseCase;

/**
 * Starting, ending and saving a game, as the menus ask for it.
 */
public interface GameSession {

    /** @return saving the game in a slot and loading it back */
    SaveGameUseCase saves();

    /** Everything starts again from zero. */
    void restart();

    /** A new game from zero: the scene that opens the story, and then the player wakes up in the refuge. */
    void beginStory();

    /** After game over: back to the start with full life; monsters and NPCs come back. */
    void retry();

    /** Ends the game: closes the window. */
    void quit();
}
