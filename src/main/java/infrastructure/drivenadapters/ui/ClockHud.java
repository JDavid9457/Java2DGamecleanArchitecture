package infrastructure.drivenadapters.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.font.TextLayout;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.util.Objects;

import domain.model.time.DayPeriod;
import domain.model.time.TimeOfDay;
import domain.usecase.view.gateway.ScreenView;

/**
 * The digital clock in the top right corner, white with a black outline,
 * with a sun by day and a moon at night centered under the numbers. The row
 * is as tall as the weapon box at its left (see {@link WeaponHud}): the
 * numbers line up with the top of the box and the sun or moon with its bottom.
 */
public class ClockHud {

    private static final float FONT_SIZE = 44f;
    private static final int OUTLINE = 2;
    // Distance from the right and top edges, in tiles
    private static final float MARGIN_TILES = 0.4f;
    private static final float ICON_TILES = 0.6f;
    // Height of the clock row, in tiles: the weapon box beside it is a square this tall
    private static final float ROW_TILES = 1.5f;
    private static final Color SUN = new Color(255, 205, 60);
    private static final Color DUSK_SUN = new Color(255, 140, 50);
    private static final Color MOON = new Color(225, 230, 255);
    private static final float ICON_BORDER = 2f;
    // How much of the moon the dark circle covers
    private static final float MOON_BITE = 0.35f;

    private final ScreenView game;

    /** @throws NullPointerException if game is null */
    public ClockHud(ScreenView game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /**
     * Draws the clock against the right edge of the screen.
     *
     * @return the row the clock takes (numbers on top, sun or moon at the bottom), so others can go beside it
     */
    public Rectangle draw(Graphics2D g2) {
        TimeOfDay time = game.clock().time();
        String text = time.toString();
        int tile = game.dimensions().tileSize();
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, FONT_SIZE));
        int textWidth = g2.getFontMetrics().stringWidth(text);
        // The top of the digits themselves (not of the font's line) touches the top of the row
        int digitsTop = (int) Math.floor(new TextLayout(text, g2.getFont(), g2.getFontRenderContext()).getBounds().getY());
        int margin = Math.round(tile * MARGIN_TILES);
        int x = game.dimensions().screenWidth() - margin - textWidth;
        int row = Math.round(tile * ROW_TILES);
        int icon = Math.round(tile * ICON_TILES);
        // Without a watch nor a phone there is only the light of the sky; the others stay where they were
        if (game.quests().knowsTheTime()) {
            outlinedText(g2, text, x, margin - digitsTop);
            drawIcon(g2, time.period(), new Rectangle(x + (textWidth - icon) / 2, margin + row - icon, icon, icon));
        }
        return new Rectangle(x, margin, textWidth, row);
    }

    private static void outlinedText(Graphics2D g2, String text, int x, int y) {
        g2.setColor(Color.black);
        for (int dx = -OUTLINE; dx <= OUTLINE; dx += OUTLINE) {
            for (int dy = -OUTLINE; dy <= OUTLINE; dy += OUTLINE) {
                g2.drawString(text, x + dx, y + dy);
            }
        }
        g2.setColor(Color.white);
        g2.drawString(text, x, y);
    }

    // A round sun by day (orange at dawn and dusk), a crescent moon at night
    private static void drawIcon(Graphics2D g2, DayPeriod period, Rectangle where) {
        int x = where.x;
        int y = where.y;
        int size = where.width;
        Area shape = new Area(new Ellipse2D.Float(x, y, size, size));
        Color color = period == DayPeriod.DAY ? SUN : DUSK_SUN;
        if (period == DayPeriod.NIGHT) {
            shape.subtract(new Area(new Ellipse2D.Float(x + size * MOON_BITE, y - size * MOON_BITE / 2, size, size)));
            color = MOON;
        }
        g2.setColor(color);
        g2.fill(shape);
        g2.setColor(Color.black);
        g2.setStroke(new BasicStroke(ICON_BORDER));
        g2.draw(shape);
        g2.setStroke(new BasicStroke());
    }
}
