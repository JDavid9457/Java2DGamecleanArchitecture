package infrastructure.drivenadapters.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * How a menu looks. CLASSIC: the game's black windows with white text.
 * TERMINAL: the screen of the old computer where the game is saved, green
 * phosphor on a dark green background with scan lines, like the monitors of
 * the 80s.
 */
enum MenuLook {
    CLASSIC,
    TERMINAL;

    private static final Color PHOSPHOR = new Color(70, 255, 120);
    private static final Color PHOSPHOR_DIM = new Color(30, 130, 60);
    private static final Color SCREEN = new Color(4, 26, 10);
    private static final Color SCAN_LINE = new Color(0, 0, 0, 70);
    private static final Color PANEL = new Color(6, 40, 16);
    private static final Color AMBER = new Color(255, 190, 60);
    private static final Color DAMAGED_RED = new Color(230, 90, 90);
    private static final Color NO_PICTURE = new Color(40, 40, 40);
    // A dark line every few rows of the screen
    private static final int SCAN_LINE_GAP = 3;
    private static final int BORDER_WIDTH = 3;
    // The blinking cursor is on half a second, off half a second
    private static final long BLINK_MILLIS = 500;
    // Pictures already turned green, by the picture they come from (forgotten when that one is)
    private static final Map<BufferedImage, BufferedImage> GREEN_PICTURES = new WeakHashMap<>();

    /** @return the color of the texts */
    Color text() {
        return this == TERMINAL ? PHOSPHOR : Color.white;
    }

    /** @return the color of what cannot be chosen */
    Color faded() {
        return this == TERMINAL ? PHOSPHOR_DIM : Color.gray;
    }

    /** @return the color of a warning (a damaged save) */
    Color alert() {
        return this == TERMINAL ? AMBER : DAMAGED_RED;
    }

    /** @return the color of an empty picture frame */
    Color noPicture() {
        return this == TERMINAL ? PANEL : NO_PICTURE;
    }

    /** @return the text with a blinking cursor after it, on the terminal; the text alone otherwise */
    String prompt(String text) {
        if (this != TERMINAL) {
            return text;
        }
        boolean cursorOn = System.currentTimeMillis() / BLINK_MILLIS % 2 == 0;
        return "> " + text.toUpperCase() + (cursorOn ? "_" : " ");
    }

    /** Fills the whole screen: on the terminal, its dark green glass with scan lines; nothing otherwise. */
    void background(Graphics2D g2, int width, int height) {
        if (this != TERMINAL) {
            return;
        }
        g2.setColor(SCREEN);
        g2.fillRect(0, 0, width, height);
        g2.setColor(SCAN_LINE);
        for (int y = 0; y < height; y += SCAN_LINE_GAP) {
            g2.fillRect(0, y, width, 1);
        }
    }

    /** A window: square and green on the terminal, the game's rounded black window otherwise. */
    void window(Graphics2D g2, Rectangle frame) {
        if (this != TERMINAL) {
            UiDraw.subWindow(g2, frame);
            return;
        }
        g2.setColor(PANEL);
        g2.fillRect(frame.x, frame.y, frame.width, frame.height);
        g2.setColor(PHOSPHOR);
        g2.setStroke(new BasicStroke(BORDER_WIDTH));
        g2.drawRect(frame.x, frame.y, frame.width, frame.height);
    }

    /** @return the picture as this look shows it: in shades of green on the terminal */
    BufferedImage picture(BufferedImage original) {
        if (this != TERMINAL) {
            return original;
        }
        return GREEN_PICTURES.computeIfAbsent(original, MenuLook::inGreen);
    }

    // Each pixel keeps its brightness, in the phosphor's green
    private static BufferedImage inGreen(BufferedImage original) {
        BufferedImage green = new BufferedImage(original.getWidth(), original.getHeight(), BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < original.getHeight(); y++) {
            for (int x = 0; x < original.getWidth(); x++) {
                int rgb = original.getRGB(x, y);
                double light = (0.3 * (rgb >> 16 & 0xFF) + 0.59 * (rgb >> 8 & 0xFF) + 0.11 * (rgb & 0xFF)) / 255;
                green.setRGB(x, y, new Color((int) (PHOSPHOR.getRed() * light),
                        (int) (PHOSPHOR.getGreen() * light), (int) (PHOSPHOR.getBlue() * light)).getRGB());
            }
        }
        return green;
    }
}
