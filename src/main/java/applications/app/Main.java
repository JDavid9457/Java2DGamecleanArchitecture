package applications.app;

import javax.swing.JFrame;
import javax.swing.WindowConstants;

import domain.usecase.text.GameText;

public class Main {
    // MAIN METHOD

    public static JFrame window;

    public static void main(String[] args) {
        try {
            start();
        } catch (RuntimeException e) {
            // The game could not start (a missing map, image, font...): explain why
            CrashReport.show(e);
        }
    }

    private static void start() {
        window = new JFrame();
        window.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE); // Close (X) button
        window.setResizable(false); // The size is chosen in Options > Graphics
        window.setTitle(GameText.WINDOW_TITLE); // Title of the Apps

        GamePanel gamePanel = new GamePanel(window);
        window.add(gamePanel);
        gamePanel.loadSettings(); // Shows the window: full screen or the saved size

        gamePanel.setupGame();
        gamePanel.startGameThread();
    }
}
