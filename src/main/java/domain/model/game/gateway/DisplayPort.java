package domain.model.game.gateway;

import domain.model.game.WindowSize;

/**
 * The window the game is shown in. The game decides how it should look;
 * the implementation (Swing) changes the real window.
 */
public interface DisplayPort {

    /**
     * Shows the game in full screen, or in a window of the given size.
     * It may take effect a moment later (on the window's own thread).
     *
     * @param fullScreen true for full screen; then the size is kept for later
     * @param windowSize size of the window when not in full screen, not null
     * @throws NullPointerException if windowSize is null
     */
    void show(boolean fullScreen, WindowSize windowSize);

    /**
     * Changes what is read in the title bar of the window.
     *
     * @param title not null
     */
    void rename(String title);

    /** Closes the window and ends the program (QUIT on the title screen). */
    void close();
}
