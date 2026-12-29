package infrastructure.drivenadapters.render;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import domain.model.geometry.Direction;

/** In the water the arms move: it is not the walking picture cut in half. */
class SwimmingLookTest {

    private static final int TILE = 48;

    private final SwimmingLook look = new SwimmingLook(new Figure(TILE), TILE);

    private int[] picture(Direction facing, int worldX, long frame) {
        BufferedImage screen = new BufferedImage(160, 160, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = screen.createGraphics();
        look.draw(g2, new SwimmingLook.Swimmer(facing, new Point(worldX, 0)), new Point(56, 56), frame);
        g2.dispose();
        return screen.getRGB(0, 0, 160, 160, null, 0, 160);
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void eachMomentOfAStrokeIsDrawnAndIsDifferent(Direction facing) {
        int[] last = new int[0];
        for (int frame = 0; frame < 56; frame += 7) {
            int[] now = picture(facing, frame + 1, frame);
            assertTrue(Arrays.stream(now).filter(rgb -> rgb >>> 24 == 255).count() > 300, "at " + frame);
            assertFalse(Arrays.equals(last, now));
            last = now;
        }
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void whoeverStopsTreadsWater(Direction facing) {
        int[] swimming = picture(facing, 1, 0);
        int[] still = swimming;
        for (int i = 0; i < 10; i++) {
            still = picture(facing, 1, 0);
        }
        assertFalse(Arrays.equals(swimming, still));
    }
}
