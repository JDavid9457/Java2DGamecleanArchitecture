package infrastructure.drivenadapters.render;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;
import java.util.Objects;

import domain.model.game.GameMap;
import domain.model.time.Daylight;
import domain.usecase.GameContext;

/**
 * The light of the time of day over the world map: a colored veil that is
 * clear by day, orange in the evening and dark blue at night, with a circle
 * of light around the player when it is dark. Inside houses there is no veil.
 * The veil is drawn once per change of light (once a game minute at most) and
 * reused every frame.
 */
public class LightingRenderer {

    private static final int OPAQUE = 255;
    // Radius of the player's light, in tiles
    private static final float LIGHT_RADIUS_TILES = 3.5f;
    // Inside this part of the radius the light is full, then it fades
    private static final float FULL_LIGHT = 0.35f;
    // At the middle of the circle a little of the night is still seen
    private static final float LIGHT_KEEPS_DARK = 0.15f;

    private final GameContext game;
    private Daylight drawnFor;
    private BufferedImage veil;

    /** @throws NullPointerException if game is null */
    public LightingRenderer(GameContext game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /** Draws the veil of the current time over whatever was drawn before. */
    public void draw(Graphics2D g2) {
        Daylight daylight = game.clock().daylight();
        if (game.world.currentMap() != GameMap.WORLD.ordinal() || daylight.darkness() == 0f) {
            return;
        }
        if (!daylight.equals(drawnFor)) {
            veil = paintVeil(daylight);
            drawnFor = daylight;
        }
        g2.drawImage(veil, 0, 0, null);
    }

    private BufferedImage paintVeil(Daylight daylight) {
        int width = game.dimensions.screenWidth();
        int height = game.dimensions.screenHeight();
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        Color dark = withAlpha(daylight.rgb(), daylight.darkness());
        if (daylight.playerLightShows()) {
            g2.setPaint(playerLight(daylight, dark));
        } else {
            g2.setColor(dark);
        }
        g2.setComposite(AlphaComposite.Src);
        g2.fillRect(0, 0, width, height);
        g2.dispose();
        return image;
    }

    // The camera keeps the player in the middle of the screen
    private RadialGradientPaint playerLight(Daylight daylight, Color dark) {
        int tile = game.dimensions.tileSize();
        float centerX = game.player().screenX + tile / 2f;
        float centerY = game.player().screenY + tile / 2f;
        Color light = withAlpha(daylight.rgb(), daylight.darkness() * LIGHT_KEEPS_DARK);
        return new RadialGradientPaint(centerX, centerY, LIGHT_RADIUS_TILES * tile,
                new float[] { 0f, FULL_LIGHT, 1f }, new Color[] { light, light, dark });
    }

    private static Color withAlpha(int rgb, float alpha) {
        return new Color(rgb >> 16 & OPAQUE, rgb >> 8 & OPAQUE, rgb & OPAQUE, Math.round(alpha * OPAQUE));
    }
}
