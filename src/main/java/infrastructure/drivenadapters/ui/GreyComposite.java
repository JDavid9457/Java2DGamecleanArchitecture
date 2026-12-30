package infrastructure.drivenadapters.ui;

import java.awt.Composite;
import java.awt.CompositeContext;
import java.awt.RenderingHints;
import java.awt.image.ColorModel;
import java.awt.image.Raster;
import java.awt.image.WritableRaster;

/**
 * Takes the colour out of whatever is already drawn: filling an area with it
 * paints nothing, it leaves there the same picture in greys. For pictures of
 * one int per pixel, like the frame of the game.
 *
 * @param amount how much colour goes, 0 (none) to 1 (all of it)
 */
record GreyComposite(float amount) implements Composite {

    private static final int BYTE = 0xFF;
    private static final int WHOLE = 256;
    // How bright each colour looks to the eye, out of 256
    private static final int RED = 77;
    private static final int GREEN = 150;
    private static final int BLUE = 29;

    @Override
    public CompositeContext createContext(ColorModel source, ColorModel destination, RenderingHints hints) {
        return new Fading(Math.round(amount * WHOLE));
    }

    private record Fading(int lost) implements CompositeContext {

        @Override
        public void dispose() {
            // It holds nothing
        }

        @Override
        public void compose(Raster source, Raster before, WritableRaster after) {
            int width = Math.min(before.getWidth(), after.getWidth());
            int height = Math.min(before.getHeight(), after.getHeight());
            int[] row = new int[width];
            for (int y = 0; y < height; y++) {
                before.getDataElements(before.getMinX(), before.getMinY() + y, width, 1, row);
                for (int x = 0; x < width; x++) {
                    row[x] = fade(row[x]);
                }
                after.setDataElements(after.getMinX(), after.getMinY() + y, width, 1, row);
            }
        }

        private int fade(int pixel) {
            int red = pixel >> 16 & BYTE;
            int green = pixel >> 8 & BYTE;
            int blue = pixel & BYTE;
            int grey = (red * RED + green * GREEN + blue * BLUE) / WHOLE;
            return pixel & 0xFF000000 | mix(red, grey) << 16 | mix(green, grey) << 8 | mix(blue, grey);
        }

        private int mix(int colour, int grey) {
            return colour + (grey - colour) * lost / WHOLE;
        }
    }
}
