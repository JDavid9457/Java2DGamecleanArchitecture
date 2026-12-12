package infrastructure.drivenadapters.ui;

import java.awt.Graphics2D;
import java.awt.Point;

/** Draws menu options, with a "&gt;" in front of the selected one. Each menu has its own spacing. */
public final class MenuCursor {

    private static final String SYMBOL = ">";

    private final int offset;

    /**
     * @param offset how far to the left of the text the "&gt;" is drawn, &gt;= 0
     * @throws IllegalArgumentException if offset is negative
     */
    public MenuCursor(int offset) {
        if (offset < 0) {
            throw new IllegalArgumentException("offset must be >= 0 but was " + offset);
        }
        this.offset = offset;
    }

    /** Draws the option at the baseline point, marked if it is selected. */
    public void option(Graphics2D g2, String text, Point at, boolean selected) {
        g2.drawString(text, at.x, at.y);
        if (selected) {
            g2.drawString(SYMBOL, at.x - offset, at.y);
        }
    }
}
