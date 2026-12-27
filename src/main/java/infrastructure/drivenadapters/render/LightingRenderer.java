package infrastructure.drivenadapters.render;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;
import java.util.Objects;

import domain.model.game.GameMap;
import domain.model.geometry.Direction;
import domain.model.time.Daylight;
import domain.usecase.view.WorldView;

/**
 * The light of the time of day over the world map: a colored veil that is
 * clear by day, orange in the evening and dark blue at night, with a circle
 * of light around the player only if they carry a flashlight: then a big
 * circle reaches ahead, the way they face. Without one the night is dark. Inside houses there is no
 * veil. The veil is drawn again only when the light changes (once a game
 * minute at most, or when the player turns with the flashlight) and reused
 * every frame.
 */
public class LightingRenderer {

    private static final int OPAQUE = 255;
    // The mine is as dark by day as by night; the houses have their lights on
    private static final Daylight UNDERGROUND = new Daylight(0.8f, 0x08060A);
    private static final Daylight INDOORS = new Daylight(0f, 0);
    // The flashlight's circle: its radius in tiles, and how far ahead of the player it reaches
    private static final float FLASHLIGHT_RADIUS_TILES = 7f;
    private static final float FLASHLIGHT_AHEAD_TILES = 1.5f;
    // Inside this part of the radius the light is full, then it fades
    private static final float FULL_LIGHT = 0.35f;
    // At the middle of the circle a little of the night is still seen
    private static final float FLASHLIGHT_KEEPS_DARK = 0.05f;

    // What the veil depends on
    private record Look(Daylight daylight, boolean flashlight, Direction facing) {
    }

    private final WorldView game;
    private Look drawnFor;
    private BufferedImage veil;

    /** @throws NullPointerException if game is null */
    public LightingRenderer(WorldView game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /** Draws the veil of the current time over whatever was drawn before. */
    public void draw(Graphics2D g2) {
        Daylight daylight = daylightHere();
        if (daylight.darkness() == 0f) {
            return;
        }
        boolean flashlight = game.isFlashlightOn();
        Look look = new Look(daylight, flashlight, flashlight ? game.player().direction() : Direction.DOWN);
        if (!look.equals(drawnFor)) {
            veil = paintVeil(look);
            drawnFor = look;
        }
        g2.drawImage(veil, 0, 0, null);
    }

    private Daylight daylightHere() {
        int map = game.world().currentMap();
        if (map == GameMap.GOLD_MINE.ordinal()) {
            return UNDERGROUND;
        }
        return map == GameMap.WORLD.ordinal() ? game.clock().daylight() : INDOORS;
    }

    private BufferedImage paintVeil(Look look) {
        Daylight daylight = look.daylight();
        int width = game.dimensions().screenWidth();
        int height = game.dimensions().screenHeight();
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        Color dark = withAlpha(daylight.rgb(), daylight.darkness());
        if (daylight.playerLightShows() && look.flashlight()) {
            g2.setPaint(playerLight(look, dark));
        } else {
            g2.setColor(dark);
        }
        g2.setComposite(AlphaComposite.Src);
        g2.fillRect(0, 0, width, height);
        g2.dispose();
        return image;
    }

    // The camera keeps the player in the middle of the screen; the light goes ahead of them
    private RadialGradientPaint playerLight(Look look, Color dark) {
        Daylight daylight = look.daylight();
        int tile = game.dimensions().tileSize();
        float ahead = FLASHLIGHT_AHEAD_TILES * tile;
        float centerX = game.player().screenX + tile / 2f + look.facing().dx() * ahead;
        float centerY = game.player().screenY + tile / 2f + look.facing().dy() * ahead;
        Color light = withAlpha(daylight.rgb(), daylight.darkness() * FLASHLIGHT_KEEPS_DARK);
        return new RadialGradientPaint(centerX, centerY, FLASHLIGHT_RADIUS_TILES * tile,
                new float[] { 0f, FULL_LIGHT, 1f }, new Color[] { light, light, dark });
    }

    private static Color withAlpha(int rgb, float alpha) {
        return new Color(rgb >> 16 & OPAQUE, rgb >> 8 & OPAQUE, rgb & OPAQUE, Math.round(alpha * OPAQUE));
    }
}
