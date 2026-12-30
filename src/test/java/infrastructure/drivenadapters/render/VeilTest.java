package infrastructure.drivenadapters.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.image.BufferedImage;

import org.junit.jupiter.api.Test;

class VeilTest {

    private static final int COLOUR = 0x3C6496;
    private static final int UNDER = 0xC81EFA;

    private static BufferedImage picture() {
        BufferedImage picture = new BufferedImage(2, 1, BufferedImage.TYPE_INT_RGB);
        picture.setRGB(0, 0, UNDER);
        picture.setRGB(1, 0, UNDER);
        return picture;
    }

    private static int rgb(BufferedImage picture, int x) {
        return picture.getRGB(x, 0) & 0xFFFFFF;
    }

    @Test
    void withoutAnyOfItNothingChanges() {
        BufferedImage picture = picture();
        Veil.cover(picture, COLOUR, 0);
        assertEquals(UNDER, rgb(picture, 0));
    }

    @Test
    void aWholeVeilIsOnlyItsColour() {
        BufferedImage picture = picture();
        Veil.cover(picture, COLOUR, 255);
        assertEquals(COLOUR, rgb(picture, 1));
    }

    @Test
    void halfAVeilIsHalfOfEachColour() {
        BufferedImage picture = picture();
        Veil.cover(picture, COLOUR, 128);
        int mixed = rgb(picture, 0);
        assertEquals((0xC8 + 0x3C) / 2.0, mixed >> 16, 2);
        assertEquals((0x1E + 0x64) / 2.0, mixed >> 8 & 0xFF, 2);
        assertEquals((0xFA + 0x96) / 2.0, mixed & 0xFF, 2);
    }

    @Test
    void eachPixelMayHaveItsOwnShade() {
        BufferedImage picture = picture();
        int[] alphas = new int[256];
        alphas[200] = 255;
        Veil.cover(picture, COLOUR, new byte[] { 0, (byte) 200 }, alphas);
        assertEquals(UNDER, rgb(picture, 0));
        assertEquals(COLOUR, rgb(picture, 1));
    }
}
