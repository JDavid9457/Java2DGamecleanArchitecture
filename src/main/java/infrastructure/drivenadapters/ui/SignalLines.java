package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

import domain.model.hack.SignalPuzzle;

/**
 * Draws the signal to line up: each line has a gap in the middle and the piece
 * that fills it slides from side to side. A finished line is green from end to
 * end; the piece also turns green while it is in its place.
 */
class SignalLines {

    private static final int MARGIN = 36;
    private static final int ROW = 34;
    private static final int THICKNESS = 14;
    private static final int GAP = 64;
    private static final Color DONE = new Color(70, 215, 110);
    private static final Color CURRENT = Color.white;
    private static final Color LINE = new Color(120, 170, 150);
    private static final Color LATER = new Color(45, 85, 72);

    /**
     * @param signal what to draw, not null
     * @param area   where, the lines from its top down; not null
     */
    void draw(Graphics2D g2, SignalPuzzle signal, Rectangle area) {
        for (int line = 0; line < signal.lines(); line++) {
            Rectangle row = new Rectangle(area.x + MARGIN, area.y + line * ROW + (ROW - THICKNESS) / 2,
                    area.width - MARGIN * 2, THICKNESS);
            if (line < signal.aligned()) {
                g2.setColor(DONE);
                g2.fill(row);
            } else {
                drawLoose(g2, signal, line, row);
            }
        }
    }

    private void drawLoose(Graphics2D g2, SignalPuzzle signal, int line, Rectangle row) {
        boolean current = line == signal.aligned();
        int side = (row.width - GAP) / 2;
        g2.setColor(current ? LINE : LATER);
        g2.fillRect(row.x, row.y + THICKNESS / 3, side, THICKNESS / 3);
        g2.fillRect(row.x + side + GAP, row.y + THICKNESS / 3, side, THICKNESS / 3);
        // The two ends of the gap
        g2.fillRect(row.x + side - 3, row.y - 3, 3, THICKNESS + 6);
        g2.fillRect(row.x + side + GAP, row.y - 3, 3, THICKNESS + 6);
        if (current) {
            g2.setColor(signal.isCentered(line) ? DONE : CURRENT);
        }
        int piece = GAP - 4;
        int x = row.x + side + 2 + (int) Math.round(signal.position(line) * side);
        g2.fillRect(x, row.y, piece, THICKNESS);
    }
}
