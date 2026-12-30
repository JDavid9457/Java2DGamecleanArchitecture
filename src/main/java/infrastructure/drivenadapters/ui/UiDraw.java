package infrastructure.drivenadapters.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;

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
    private static final int MAX_CACHED_WINDOWS = 24;

    // Rounded translucent windows are expensive to rasterize every frame in software Java2D
    private static final Map<Long, BufferedImage> WINDOW_CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, BufferedImage> eldest) {
            return size() > MAX_CACHED_WINDOWS;
        }
    };

    private UiDraw() {
    }

    /** Black rounded window with a white border (dialogue boxes, menus...). */
    public static void subWindow(Graphics2D g2, Rectangle frame) {
        if (frame.width <= 0 || frame.height <= 0) {
            return;
        }
        long key = ((long) frame.width << 32) | (frame.height & 0xFFFFFFFFL);
        BufferedImage cached = WINDOW_CACHE.get(key);
        if (cached == null) {
            cached = renderSubWindow(frame.width, frame.height);
            WINDOW_CACHE.put(key, cached);
        }
        g2.drawImage(cached, frame.x, frame.y, null);
    }

    private static BufferedImage renderSubWindow(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D canvas = image.createGraphics();
        canvas.setColor(WINDOW_BACKGROUND);
        canvas.fillRoundRect(0, 0, width, height, WINDOW_ROUNDING, WINDOW_ROUNDING);
        canvas.setColor(Color.white);
        canvas.setStroke(new BasicStroke(BORDER_WIDTH));
        canvas.drawRoundRect(BORDER_INSET, BORDER_INSET,
                width - BORDER_INSET * 2, height - BORDER_INSET * 2, BORDER_ROUNDING, BORDER_ROUNDING);
        canvas.dispose();
        return image;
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
