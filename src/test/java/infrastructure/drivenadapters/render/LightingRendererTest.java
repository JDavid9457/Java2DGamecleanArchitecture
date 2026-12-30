package infrastructure.drivenadapters.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.item.FlashlightUseCase;
import org.junit.jupiter.api.Test;

/** Draws the light of the hour over a white screen and looks at the pixels. */
class LightingRendererTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final LightingRenderer lighting = new LightingRenderer(game);

    private BufferedImage whiteScreenWithLight() {
        BufferedImage screen = new BufferedImage(game.dimensions().screenWidth(), game.dimensions().screenHeight(),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = screen.createGraphics();
        g2.setColor(Color.white);
        g2.fillRect(0, 0, screen.getWidth(), screen.getHeight());
        g2.dispose();
        lighting.draw(screen);
        return screen;
    }

    private static int brightness(BufferedImage screen, int x, int y) {
        Color color = new Color(screen.getRGB(x, y));
        return color.getRed() + color.getGreen() + color.getBlue();
    }

    @Test
    void byDayNothingChanges() {
        BufferedImage screen = whiteScreenWithLight();

        assertEquals(Color.white.getRGB(), screen.getRGB(5, 5));
    }

    // At night, without a flashlight, it is dark even where the player stands
    @Test
    void atNightWithoutAFlashlightEverythingIsDark() {
        game.clock().advance(15 * 60);

        BufferedImage screen = whiteScreenWithLight();

        int corner = brightness(screen, 5, 5);
        int player = brightness(screen, game.player().screenX + 24, game.player().screenY + 24);
        assertTrue(corner < 3 * 255 / 2, "the corner should be dark: " + corner);
        assertEquals(corner, player, "no light around the player");
    }

    // With a flashlight the player's surroundings are lit
    @Test
    void atNightTheFlashlightLightsAroundThePlayer() {
        game.player().inventory().add(new FlashlightUseCase(game.events()));
        game.clock().advance(15 * 60);

        BufferedImage screen = whiteScreenWithLight();

        int corner = brightness(screen, 5, 5);
        int player = brightness(screen, game.player().screenX + 24, game.player().screenY + 24);
        assertTrue(player > corner + 200, "the player should be lit: " + player + " vs " + corner);
    }

    @Test
    void theEveningIsDarkerThanTheAfternoon() {
        game.clock().advance(9 * 60);
        int afternoon = brightness(whiteScreenWithLight(), 5, 5);

        game.clock().advance(2 * 60);
        int evening = brightness(whiteScreenWithLight(), 5, 5);

        assertTrue(evening < afternoon);
    }

    @Test
    void insideHousesThereIsNoNight() {
        game.clock().advance(15 * 60);
        game.world().goToMap(GameMap.INTERIOR.ordinal());

        assertEquals(Color.white.getRGB(), whiteScreenWithLight().getRGB(5, 5));
    }
}
