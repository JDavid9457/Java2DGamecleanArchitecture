package applications.app;

import javax.swing.JFrame;
import javax.swing.WindowConstants;

import domain.model.text.Language;
import domain.model.text.Phrasebook;
import infrastructure.drivenadapters.text.ResourceTextRepository;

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
        // Until the settings are read, so that even an error at the start has its words
        Phrasebook.use(new ResourceTextRepository().load(Language.DEFAULT));
        window = new JFrame();
        window.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE); // Close (X) button
        window.setResizable(false); // The size is chosen in Options > Graphics

        GamePanel gamePanel = new GamePanel(window);
        window.add(gamePanel);
        gamePanel.loadSettings(); // Shows the window: full screen or the saved size

        gamePanel.setupGame();
        gamePanel.startGameThread();
    }
}
