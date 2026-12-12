package infrastructure.drivenadapters.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.FontMetrics;
import java.awt.Rectangle;

import domain.model.geometry.Box;

/** Small drawing helpers shared by all screens. */
public final class UiDraw {

    private static final Color WINDOW_BACKGROUND = new Color(0, 0, 0, 210);
    private static final int WINDOW_ROUNDING = 35;
    // The white border is drawn inside the window, this far from its edge
    private static final int BORDER_INSET = 5;
    private static final int BORDER_WIDTH = 5;
    private static final int BORDER_ROUNDING = 25;
    private static final String LINE_BREAK = "\n";

    private UiDraw() {
    }

    /** Black rounded window with a white border (dialogue boxes, menus...). */
    public static void subWindow(Graphics2D g2, Rectangle frame) {
        g2.setColor(WINDOW_BACKGROUND);
        g2.fillRoundRect(frame.x, frame.y, frame.width, frame.height, WINDOW_ROUNDING, WINDOW_ROUNDING);

        g2.setColor(Color.white);
        g2.setStroke(new BasicStroke(BORDER_WIDTH));
        g2.drawRoundRect(frame.x + BORDER_INSET, frame.y + BORDER_INSET,
                frame.width - BORDER_INSET * 2, frame.height - BORDER_INSET * 2, BORDER_ROUNDING, BORDER_ROUNDING);
    }

    /** X position that centers the text on a screen of the given width. */
    public static int centeredX(Graphics2D g2, String text, int screenWidth) {
        return screenWidth / 2 - textWidth(g2, text) / 2;
    }

    /** X position so the text ends exactly at tailX. */
    public static int rightAlignedX(Graphics2D g2, String text, int tailX) {
        return tailX - textWidth(g2, text);
    }

    /**
     * Draws text that may contain "\n", one line below the other.
     *
     * @param start baseline of the first line
     * @return the y of the line after the last one
     */
    public static int lines(Graphics2D g2, String text, Point start, int lineHeight) {
        int y = start.y;
        for (String line : text.split(LINE_BREAK)) {
            g2.drawString(line, start.x, y);
            y += lineHeight;
        }
        return y;
    }

    /**
     * Area a line of text covers on screen, from the top of its tallest letter
     * to the bottom of its lowest one, widened to the left by {@code extraLeft}
     * (for example to include a menu cursor).
     *
     * @param baseline where the text is drawn, as in drawString
     */
    public static Box textArea(Graphics2D g2, String text, Point baseline, int extraLeft) {
        FontMetrics metrics = g2.getFontMetrics();
        int top = baseline.y - metrics.getAscent();
        return new Box(baseline.x - extraLeft, top, textWidth(g2, text) + extraLeft,
                metrics.getAscent() + metrics.getDescent());
    }

    private static int textWidth(Graphics2D g2, String text) {
        return (int) g2.getFontMetrics().getStringBounds(text, g2).getWidth();
    }
}
