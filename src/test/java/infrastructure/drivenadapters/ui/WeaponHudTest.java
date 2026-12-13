package infrastructure.drivenadapters.ui;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.item.Axe;
import infrastructure.drivenadapters.render.SpriteRepository;
import org.junit.jupiter.api.Test;

/** Draws the weapon box on an image and compares what is inside it. */
class WeaponHudTest {

    private final GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final WeaponHud hud = new WeaponHud(game, new SpriteRepository(48));

    private int[] insideTheBox() {
        BufferedImage screen = new BufferedImage(game.dimensions.screenWidth(), game.dimensions.screenHeight(),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = screen.createGraphics();
        hud.draw(g2);
        g2.dispose();
        Rectangle box = hud.box();
        return screen.getRGB(box.x + 6, box.y + 6, box.width - 12, box.height - 12, null, 0, box.width - 12);
    }

    @Test
    void theBoxIsInTheTopRightCornerInsideTheScreen() {
        Rectangle box = hud.box();

        assertTrue(box.x + box.width <= game.dimensions.screenWidth());
        assertTrue(box.x > game.dimensions.screenWidth() / 2);
        assertTrue(box.y < game.dimensions.screenHeight() / 4);
    }

    // The sword and the axe look different, so the box shows which one is in hand
    @Test
    void theBoxChangesWhenAnotherWeaponIsEquipped() {
        int[] sword = insideTheBox();

        game.player().equip(new Axe(game));
        int[] axe = insideTheBox();

        assertTrue(Arrays.stream(sword).distinct().count() > 2, "the sword picture should be drawn");
        assertNotEquals(Arrays.hashCode(sword), Arrays.hashCode(axe));
    }
}
