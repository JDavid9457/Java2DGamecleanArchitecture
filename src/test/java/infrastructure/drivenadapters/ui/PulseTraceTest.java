package infrastructure.drivenadapters.ui;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import domain.model.hack.PulseWave;

class PulseTraceTest {

    private static final Rectangle GRAPH = new Rectangle(10, 20, 300, 100);
    private static final PulseTrace.Look CLEAN = new PulseTrace.Look(Color.green, 0, false);
    private static final PulseTrace.Look TREMBLING = new PulseTrace.Look(Color.green, 9, false);
    private static final PulseWave TALLEST = new PulseWave(40, 100);

    private static int[] drawn(PulseWave wave, PulseTrace.Look look, int frame) {
        BufferedImage image = new BufferedImage(320, 140, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        new PulseTrace(GRAPH).draw(g2, wave, look, frame);
        g2.dispose();
        return image.getRGB(0, 0, 320, 140, null, 0, 320);
    }

    @Test
    void theSignalMoves() {
        assertFalse(Arrays.equals(drawn(TALLEST, CLEAN, 10), drawn(TALLEST, CLEAN, 11)));
    }

    @Test
    void theSameMomentLooksTheSame() {
        assertArrayEquals(drawn(TALLEST, TREMBLING, 10), drawn(TALLEST, TREMBLING, 10));
        assertFalse(Arrays.equals(drawn(TALLEST, CLEAN, 10), drawn(TALLEST, TREMBLING, 10)));
    }

    @Test
    void theTallestSignalNeverLeavesTheGraph() {
        int black = Color.black.getRGB();
        for (int frame = 0; frame < 200; frame++) {
            int[] pixels = drawn(TALLEST, CLEAN, frame);
            for (int i = 0; i < pixels.length; i++) {
                int y = i / 320;
                assertFalse(pixels[i] != black && (y < GRAPH.y || y > GRAPH.y + GRAPH.height), "row " + y);
            }
        }
    }
}
