package applications.app;

import java.lang.System.Logger.Level;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import domain.model.exceptions.TechnicalException;
import domain.usecase.text.GameText;

/**
 * The last line of defense: an error nobody could handle. It is logged with
 * its full stack trace and the player sees a dialog instead of a frozen window.
 */
public final class CrashReport {

    private static final System.Logger LOG = System.getLogger(CrashReport.class.getName());

    private CrashReport() {
    }

    /**
     * @param error what went wrong, not null
     */
    public static void show(Throwable error) {
        LOG.log(Level.ERROR, "The game crashed", error);
        String text = GameText.CRASH_MESSAGE.formatted(describe(error));
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(Main.window, text,
                GameText.ERROR_TITLE, JOptionPane.ERROR_MESSAGE));
    }

    // A technical error already explains itself ("[T001] Image not found: ..."); anything else is a bug
    private static String describe(Throwable error) {
        if (error instanceof TechnicalException) {
            return error.getMessage();
        }
        return error.toString();
    }
}
