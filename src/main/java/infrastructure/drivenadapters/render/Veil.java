package infrastructure.drivenadapters.render;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/**
 * Covers a whole picture with a see-through colour: the night, the rain. It
 * mixes the pixels itself, because Java2D takes some ten times longer to do
 * the same, and at 60 frames a second that is most of the time there is.
 */
final class Veil {

    private static final int RED_AND_BLUE = 0xFF00FF;
    private static final int GREEN = 0x00FF00;
    // 256 instead of 255: to divide by it is only to move the bits
    private static final int BITS = 8;
    private static final int WHOLE = 1 << BITS;

    private Veil() {
    }

    /**
     * The same on every pixel.
     *
     * @param picture of TYPE_INT_RGB, not null
     * @param rgb     the colour
     * @param alpha   how much of it, 0 (nothing) to 255 (only the colour)
     */
    static void cover(BufferedImage picture, int rgb, int alpha) {
        int[] pixels = pixelsOf(picture);
        int cover = weightOf(alpha);
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = mix(pixels[i], rgb, cover);
        }
    }

    /**
     * More on some pixels than on others.
     *
     * @param picture of TYPE_INT_RGB, not null
     * @param rgb     the colour
     * @param shades  for each pixel, row by row, the index of its alpha (0 to 255, as an unsigned byte)
     * @param alphas  the 256 alphas those indexes stand for, each from 0 to 255
     */
    static void cover(BufferedImage picture, int rgb, byte[] shades, int[] alphas) {
        int[] pixels = pixelsOf(picture);
        int[] weights = new int[alphas.length];
        for (int i = 0; i < weights.length; i++) {
            weights[i] = weightOf(alphas[i]);
        }
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = mix(pixels[i], rgb, weights[Byte.toUnsignedInt(shades[i])]);
        }
    }

    private static int[] pixelsOf(BufferedImage picture) {
        return ((DataBufferInt) picture.getRaster().getDataBuffer()).getData();
    }

    // 255 becomes 256: the whole colour
    private static int weightOf(int alpha) {
        return alpha + (alpha >> BITS - 1);
    }

    // Red and blue at once: there is room between them
    private static int mix(int under, int over, int cover) {
        int rest = WHOLE - cover;
        int redAndBlue = (under & RED_AND_BLUE) * rest + (over & RED_AND_BLUE) * cover >>> BITS & RED_AND_BLUE;
        int green = (under & GREEN) * rest + (over & GREEN) * cover >>> BITS & GREEN;
        return redAndBlue | green;
    }
}
