package infrastructure.drivenadapters.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

import domain.model.game.GameMap;
import domain.model.time.SunShadow;
import domain.usecase.view.gateway.WorldView;

/**
 * Paints the shadow of a picture on the ground: its outline, lying down away
 * from the sun, and a small dark spot under its feet, which is there also at
 * night and indoors.
 */
public class ShadowPainter {

    private static final float SPOT_STRENGTH = 0.28f;
    private static final float SPOT_WIDTH = 0.75f;
    private static final float SPOT_HEIGHT = 0.3f;
    // With rain the sun is covered
    private static final float CLOUDS = 0.75f;
    private static final int OPAQUE = 255;

    // A picture in black, the row its feet stand on and how wide what is painted is
    private record Outline(BufferedImage black, int feet, int width) {
    }

    private final WorldView game;
    private final Map<BufferedImage, Outline> outlines = new WeakHashMap<>();

    /** @throws NullPointerException if game is null */
    public ShadowPainter(WorldView game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /** @return the sun where the player is: only outdoors, and weaker with rain */
    public SunShadow sun() {
        if (game.world().currentMap() != GameMap.WORLD.ordinal()) {
            return SunShadow.NONE;
        }
        // Quantized in 10% steps so TreeRenderer does not rebuild every tree shadow on every rain-fade frame
        float cloudStep = Math.round(game.weather().intensity() * 10f) / 10f;
        return SunShadow.at(game.clock().time()).dimmed(1f - CLOUDS * cloudStep);
    }

    /**
     * Someone's shadow: under their feet and, with sun, on the ground behind them.
     *
     * @param g2      where to draw, not null
     * @param picture how they look now, not null
     * @param at      where its top left corner is on screen, not null
     */
    public void drawFor(Graphics2D g2, BufferedImage picture, Point at) {
        Outline outline = outlines.computeIfAbsent(picture, ShadowPainter::outlineOf);
        drawSpot(g2, outline.width(), new Point(at.x + picture.getWidth() / 2, at.y + outline.feet()));
        drawCast(g2, outline, at, sun());
    }

    private static void drawCast(Graphics2D g2, Outline outline, Point at, SunShadow sun) {
        if (!sun.isVisible()) {
            return;
        }
        int feet = outline.feet();
        // Every row slides sideways and comes closer to the feet, the more the higher it is
        AffineTransform lying = new AffineTransform(1, 0, -sun.lean(), sun.length(),
                at.x + sun.lean() * feet, at.y + feet - sun.length() * feet);
        Sprites.setOpacity(g2, sun.strength());
        g2.drawImage(outline.black(), lying, null);
        Sprites.setOpacity(g2, 1f);
    }

    private static void drawSpot(Graphics2D g2, int figureWidth, Point feet) {
        int width = Math.round(figureWidth * SPOT_WIDTH);
        int height = Math.round(width * SPOT_HEIGHT);
        g2.setColor(new Color(0f, 0f, 0f, SPOT_STRENGTH));
        g2.fillOval(feet.x - width / 2, feet.y - height * 2 / 3, width, height);
    }

    private static Outline outlineOf(BufferedImage picture) {
        BufferedImage black = new BufferedImage(picture.getWidth(), picture.getHeight(), BufferedImage.TYPE_INT_ARGB);
        int feet = 0;
        int left = picture.getWidth();
        int right = 0;
        int width = picture.getWidth();
        int[] pixels = picture.getRGB(0, 0, width, picture.getHeight(), null, 0, width);
        for (int y = 0; y < picture.getHeight(); y++) {
            for (int x = 0; x < width; x++) {
                int alpha = pixels[y * width + x] >>> 24;
                pixels[y * width + x] = alpha << 24;
                if (alpha == OPAQUE) {
                    feet = y + 1;
                    left = Math.min(left, x);
                    right = Math.max(right, x + 1);
                }
            }
        }
        black.setRGB(0, 0, width, picture.getHeight(), pixels, 0, width);
        return new Outline(black, feet, Math.max(0, right - left));
    }
}
