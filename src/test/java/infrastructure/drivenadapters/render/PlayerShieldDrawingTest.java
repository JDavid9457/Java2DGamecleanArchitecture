package infrastructure.drivenadapters.render;

import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.item.BlueShieldUseCase;
import org.junit.jupiter.api.Test;

/** With Space held the shield in hand is drawn in front of the player. */
class PlayerShieldDrawingTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final PlayerRenderer renderer = new PlayerRenderer(game, new SpriteRepository(48));

    // The pixels around the player
    private int[] drawn() {
        BufferedImage screen = new BufferedImage(game.dimensions().screenWidth(), game.dimensions().screenHeight(),
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = screen.createGraphics();
        renderer.draw(g2, game.player());
        g2.dispose();
        int x = game.player().screenX - 24;
        int y = game.player().screenY - 24;
        return screen.getRGB(x, y, 96, 96, null, 0, 96);
    }

    @Test
    void theRaisedShieldShowsInEveryDirection() {
        for (Direction facing : Direction.values()) {
            game.player().face(facing);
            game.player().guard().lower();
            int[] lowered = drawn();

            game.player().guard().hold();

            assertNotEquals(Arrays.hashCode(lowered), Arrays.hashCode(drawn()), facing.name());
        }
    }

    @Test
    void itIsTheShieldInHand() {
        game.player().guard().hold();
        int[] wood = drawn();

        game.player().equip(new BlueShieldUseCase(game.events()));

        assertNotEquals(Arrays.hashCode(wood), Arrays.hashCode(drawn()));
    }
}
