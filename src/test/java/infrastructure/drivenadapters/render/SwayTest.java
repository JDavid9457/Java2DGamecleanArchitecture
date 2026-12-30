package infrastructure.drivenadapters.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.awt.image.BufferedImage;

import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;

/** The top of a tree moves with the wind, its foot does not. */
class SwayTest {

    private static final int SIDE = 48;
    private static final int RED = 0xffff0000;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(SIDE, new GridSize(20, 12)));
    private final Sway sway = new Sway(game);
    private final BufferedImage post = post();

    // A red line from top to bottom, in the middle
    private static BufferedImage post() {
        BufferedImage image = new BufferedImage(SIDE, SIDE, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < SIDE; y++) {
            image.setRGB(SIDE / 2, y, RED);
        }
        return image;
    }

    @Test
    void theTopMovesAndTheFootStays() {
        int middle = SIDE / 2 + Sway.margin(SIDE);

        BufferedImage bent = sway.bend(post, -4);

        assertEquals(RED, bent.getRGB(middle - 4, 0));
        assertEquals(RED, bent.getRGB(middle, SIDE - 1));
    }

    @Test
    void theSamePictureIsUsedAgain() {
        assertSame(sway.bend(post, 3), sway.bend(post, 3));
    }

    @Test
    void indoorsThereIsNoWind() {
        game.world().goToMap(1);

        assertEquals(0, sway.shiftAt(5, 5, SIDE));
    }
}
