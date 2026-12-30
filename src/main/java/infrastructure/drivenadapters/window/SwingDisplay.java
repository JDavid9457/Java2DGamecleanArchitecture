package infrastructure.drivenadapters.window;

import java.awt.Dimension;
import java.awt.GraphicsDevice;
import java.util.Objects;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import domain.model.game.WindowSize;
import domain.model.game.gateway.DisplayPort;

/**
 * Changes the real Swing window: full screen, or a window of the chosen size.
 * The game panel is resized and the frame fitted around it; the game picture
 * is scaled to the panel when it is drawn.
 */
public class SwingDisplay implements DisplayPort {

    private final JFrame window;
    private final JComponent panel;

    /**
     * @param window the game window, not null
     * @param panel  the component the game is drawn on, inside the window, not null
     * @throws NullPointerException if an argument is null
     */
    public SwingDisplay(JFrame window, JComponent panel) {
        this.window = Objects.requireNonNull(window, "window");
        this.panel = Objects.requireNonNull(panel, "panel");
    }

    @Override
    public void show(boolean fullScreen, WindowSize windowSize) {
        Objects.requireNonNull(windowSize, "windowSize");
        // Swing windows may only be changed on Swing's own thread
        SwingUtilities.invokeLater(() -> apply(fullScreen, windowSize));
    }

    @Override
    public void rename(String title) {
        SwingUtilities.invokeLater(() -> window.setTitle(title));
    }

    // The program ends here, outside the domain: the game only asks to close
    @Override
    public void close() {
        SwingUtilities.invokeLater(() -> {
            window.dispose();
            System.exit(0);
        });
    }

    private void apply(boolean fullScreen, WindowSize windowSize) {
        GraphicsDevice device = window.getGraphicsConfiguration().getDevice();
        // Already in full screen and staying there: nothing to rebuild
        if (!(fullScreen && isFullScreen(device))) {
            leaveFullScreen(device);
            showWindow(!fullScreen, windowSize);
            if (fullScreen) {
                device.setFullScreenWindow(window);
            }
        }
        // The keys go to the panel again after the window is rebuilt
        panel.requestFocusInWindow();
    }

    private boolean isFullScreen(GraphicsDevice device) {
        return device.getFullScreenWindow() == window;
    }

    private void leaveFullScreen(GraphicsDevice device) {
        if (isFullScreen(device)) {
            device.setFullScreenWindow(null);
        }
    }

    // A normal window with the panel at the chosen size, centred on the screen
    private void showWindow(boolean decorated, WindowSize windowSize) {
        setDecorated(decorated);
        panel.setPreferredSize(new Dimension(windowSize.width(), windowSize.height()));
        window.pack();
        window.setLocationRelativeTo(null);
        window.setVisible(true);
    }

    // The title bar can only be added or removed while the window is hidden (not displayable)
    private void setDecorated(boolean decorated) {
        if (window.isUndecorated() == decorated) {
            window.dispose();
            window.setUndecorated(!decorated);
        }
    }
}
