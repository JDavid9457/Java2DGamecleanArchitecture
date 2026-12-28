package infrastructure.drivenadapters.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;

/**
 * How someone in the water looks: only the head and shoulders stick out,
 * bobbing up and down, with rings of water spreading around them.
 */
final class SwimmingLook {

    // Part of the picture above the water, and how far down it sinks, as parts of a tile
    private static final float SHOWN = 0.55f;
    private static final float SINK = 0.3f;
    // It bobs a couple of pixels every so many frames
    private static final int BOB_FRAMES = 20;
    private static final int BOB_PIXELS = 2;
    // Rings: they spread over this many frames, the inner one half a cycle behind
    private static final int RING_FRAMES = 40;
    private static final float RING_SMALLEST = 0.6f;
    private static final float RING_GROWTH = 0.5f;
    private static final float RING_HEIGHT = 0.22f;
    private static final int RING_ALPHA = 200;
    private static final Color WATER_LINE = new Color(255, 255, 255, 150);

    private final int tile;

    /** @param tile size of a tile on screen, in pixels */
    SwimmingLook(int tile) {
        this.tile = tile;
    }

    /**
     * @param picture the walking picture of the swimmer, one tile big
     * @param at      where the picture would be drawn on land
     * @param frame   a counter that grows every frame, for the movement of the water
     */
    void draw(Graphics2D g2, BufferedImage picture, Point at, long frame) {
        int shown = Math.round(picture.getHeight() * SHOWN);
        int bob = (frame / BOB_FRAMES) % 2 == 0 ? 0 : BOB_PIXELS;
        int top = at.y - (picture.getHeight() - tile) + Math.round(tile * SINK) + bob;
        int left = at.x + (tile - picture.getWidth()) / 2;
        g2.drawImage(picture.getSubimage(0, 0, picture.getWidth(), shown), left, top, null);
        int waterLine = top + shown;
        drawRing(g2, at.x + tile / 2, waterLine, (int) (frame % RING_FRAMES));
        drawRing(g2, at.x + tile / 2, waterLine, (int) ((frame + RING_FRAMES / 2) % RING_FRAMES));
        g2.setColor(WATER_LINE);
        g2.drawLine(at.x + tile / 5, waterLine, at.x + tile * 4 / 5, waterLine);
    }

    // A ring grows from the swimmer and fades as it goes
    private void drawRing(Graphics2D g2, int centerX, int centerY, int age) {
        float grown = (float) age / RING_FRAMES;
        int width = Math.round(tile * (RING_SMALLEST + RING_GROWTH * grown));
        int height = Math.round(width * RING_HEIGHT);
        g2.setColor(new Color(255, 255, 255, Math.round(RING_ALPHA * (1 - grown))));
        g2.drawOval(centerX - width / 2, centerY - height / 2, width, height);
    }
}
