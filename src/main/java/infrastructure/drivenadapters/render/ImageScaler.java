package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;

/**
 * Scales a picture and keeps it in the format that is painted fastest, whatever the format of its file:
 * without transparency if it has none.
 */
public class ImageScaler {

    private static final int ALPHA_SHIFT = 24;
    private static final int OPAQUE = 255;

    /**
     * @param original not null
     * @param width    pixels of the result, &gt;= 1
     * @param height   pixels of the result, &gt;= 1
     * @return a new picture of that size
     */
    public BufferedImage scale(BufferedImage original, int width, int height) {
        BufferedImage scaled = scaledTo(BufferedImage.TYPE_INT_ARGB, original, width, height);
        return isOpaque(scaled) ? scaledTo(BufferedImage.TYPE_INT_RGB, original, width, height) : scaled;
    }

    private static BufferedImage scaledTo(int type, BufferedImage original, int width, int height) {
        BufferedImage scaled = new BufferedImage(width, height, type);
        Graphics2D g2 = scaled.createGraphics();
        g2.drawImage(original, 0, 0, width, height, null);
        g2.dispose();
        return scaled;
    }

    private static boolean isOpaque(BufferedImage image) {
        int[] pixels = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
        return Arrays.stream(pixels).allMatch(pixel -> pixel >>> ALPHA_SHIFT == OPAQUE);
    }
}
