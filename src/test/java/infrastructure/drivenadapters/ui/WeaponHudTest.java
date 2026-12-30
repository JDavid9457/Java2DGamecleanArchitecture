package infrastructure.drivenadapters.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import domain.model.game.Ammo;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.item.AxeUseCase;
import domain.usecase.item.PistolUseCase;
import infrastructure.drivenadapters.render.SpriteRepository;
import org.junit.jupiter.api.Test;

/** Draws the weapon box on an image and compares what is inside it. */
class WeaponHudTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final WeaponHud hud = new WeaponHud(game, new SpriteRepository(48));
    // Where a clock would be: against the right edge, at the top
    private final Rectangle clock = new Rectangle(830, 19, 110, 70);

    private int[] insideTheBox() {
        BufferedImage screen = new BufferedImage(game.dimensions().screenWidth(), game.dimensions().screenHeight(),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = screen.createGraphics();
        hud.draw(g2, clock);
        g2.dispose();
        Rectangle box = hud.box(clock);
        return screen.getRGB(box.x + 6, box.y + 6, box.width - 12, box.height - 12, null, 0, box.width - 12);
    }

    // Like the reference: the weapon on the left, the clock beside it, lined up at the top and at the bottom
    @Test
    void theBoxGoesLeftOfTheClockLinedUpWithIt() {
        Rectangle box = hud.box(clock);

        assertTrue(box.x + box.width < clock.x);
        assertEquals(clock.y, box.y);
        assertEquals(clock.y + clock.height, box.y + box.height);
        assertTrue(box.x > game.dimensions().screenWidth() / 2);
    }

    // The sword and the axe look different, so the box shows which one is in hand
    @Test
    void theBoxChangesWhenAnotherWeaponIsEquipped() {
        int[] sword = insideTheBox();

        game.player().equip(new AxeUseCase(game.events()));
        int[] axe = insideTheBox();

        assertTrue(Arrays.stream(sword).distinct().count() > 2, "the sword picture should be drawn");
        assertNotEquals(Arrays.hashCode(sword), Arrays.hashCode(axe));
    }

    // The rounds are part of the box: nothing is drawn beside it
    @Test
    void theRoundsOfAGunGoInsideTheBox() {
        game.player().equip(new PistolUseCase(game.events()));
        int[] none = insideTheBox();
        game.player().pouch().add(Ammo.BULLET, 281);
        int[] many = insideTheBox();
        assertNotEquals(Arrays.hashCode(none), Arrays.hashCode(many));

        BufferedImage screen = new BufferedImage(960, 576, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = screen.createGraphics();
        hud.draw(g2, clock);
        g2.dispose();
        int left = hud.box(clock).x - 4;
        assertTrue(Arrays.stream(screen.getRGB(0, 0, left, 200, null, 0, left)).allMatch(rgb -> rgb == 0xFF000000));
    }
}
