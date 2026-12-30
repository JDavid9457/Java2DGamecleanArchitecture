package infrastructure.drivenadapters.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import org.junit.jupiter.api.Test;

/** The money goes under the clock row, against its right edge, and paints something there. */
class MoneyHudTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final MoneyHud hud = new MoneyHud(game);
    private final Rectangle clockRow = new Rectangle(760, 19, 180, 72);

    @Test
    void itIsUnderTheClockAgainstItsRightEdge() {
        BufferedImage screen = new BufferedImage(960, 576, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = screen.createGraphics();
        Rectangle money = hud.draw(g2, clockRow);
        g2.dispose();

        assertTrue(money.y >= clockRow.y + clockRow.height);
        assertEquals(clockRow.x + clockRow.width, money.x + money.width);
        int painted = 0;
        for (int x = money.x; x < money.x + money.width; x++) {
            if (screen.getRGB(x, money.y + money.height / 2) != 0xFF000000) {
                painted++;
            }
        }
        assertTrue(painted > 0);
    }
}
