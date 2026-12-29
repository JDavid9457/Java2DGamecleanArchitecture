package infrastructure.drivenadapters.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.Locale;
import java.util.Objects;

import domain.model.game.Sprite;
import domain.model.geometry.Direction;

/**
 * How someone in the water looks. On the move they do the front crawl: one
 * arm and then the other reaches over the water, with a wake of foam behind.
 * Still, they tread water, with rings spreading around them.
 */
final class SwimmingLook {

    /**
     * Who swims.
     *
     * @param facing which way they look, not null
     * @param place  where they are in the world: it tells if they move, not null
     */
    record Swimmer(Direction facing, Point place) {
    }

    private static final String PICTURES = "player/boy_";
    private static final int STROKE_PICTURES = 8;
    private static final int STROKE_FRAMES = 7;
    private static final int TREAD_PICTURES = 4;
    private static final int TREAD_FRAMES = 14;
    // Where the surface of the water is, from the top of the pictures and of the tile, as parts of them
    private static final double SURFACE_IN_PICTURE = 0.66;
    private static final double SURFACE_IN_TILE = 0.62;
    // Rings: they spread over this many frames, the inner one half a cycle behind
    private static final int RING_FRAMES = 40;
    private static final float RING_SMALLEST = 0.6f;
    private static final float RING_GROWTH = 0.5f;
    private static final float RING_HEIGHT = 0.22f;
    private static final int RING_ALPHA = 200;
    // The foam the feet leave: bubbles that stay behind and vanish
    private static final int BUBBLES = 9;
    private static final int BUBBLE_FRAMES = 27;
    private static final double WAKE_START = 0.3;
    private static final double WAKE_LENGTH = 0.6;
    private static final double WAKE_WIDTH = 0.16;
    private static final int BUBBLE_SIZE = 7;
    // A stroke does not stop between one step and the next
    private static final int STILL_AFTER_FRAMES = 6;

    private final Figure figure;
    private final int tile;
    private Point lastPlace = new Point();
    private int stillFrames;

    /**
     * @param figure the pictures at the size of the player, not null
     * @param tile   size of a tile on screen, in pixels
     */
    SwimmingLook(Figure figure, int tile) {
        this.figure = Objects.requireNonNull(figure, "figure");
        this.tile = tile;
    }

    /**
     * @param swimmer who it is, not null
     * @param at      top left corner of their tile on the screen
     * @param frame   a counter that grows every frame, for the movement
     */
    void draw(Graphics2D g2, Swimmer swimmer, Point at, long frame) {
        Direction facing = swimmer.facing();
        stillFrames = swimmer.place().equals(lastPlace) ? stillFrames + 1 : 0;
        lastPlace = swimmer.place();
        Point surface = new Point(at.x + tile / 2, at.y + (int) Math.round(tile * SURFACE_IN_TILE));
        if (stillFrames > STILL_AFTER_FRAMES) {
            drawRing(g2, surface, (int) (frame % RING_FRAMES));
            drawRing(g2, surface, (int) ((frame + RING_FRAMES / 2) % RING_FRAMES));
            drawPicture(g2, picture("tread", facing, frame / TREAD_FRAMES % TREAD_PICTURES), surface);
        } else {
            boolean wakeInFront = facing == Direction.UP;
            if (!wakeInFront) {
                drawWake(g2, facing, surface, frame);
            }
            drawPicture(g2, picture("swim", facing, frame / STROKE_FRAMES % STROKE_PICTURES), surface);
            if (wakeInFront) {
                drawWake(g2, facing, surface, frame);
            }
        }
    }

    // They are numbered from 1
    private static Sprite picture(String what, Direction facing, long index) {
        return Sprite.tile(PICTURES + what + "_" + facing.name().toLowerCase(Locale.ROOT) + "_" + (index + 1));
    }

    private void drawPicture(Graphics2D g2, Sprite sprite, Point surface) {
        BufferedImage picture = figure.image(sprite);
        g2.drawImage(picture, surface.x - picture.getWidth() / 2,
                surface.y - (int) Math.round(picture.getHeight() * SURFACE_IN_PICTURE), null);
    }

    // Each bubble is born at the feet and stays behind, a little to one side
    private void drawWake(Graphics2D g2, Direction facing, Point surface, long frame) {
        for (int i = 0; i < BUBBLES; i++) {
            double age = (double) ((frame + (long) i * BUBBLE_FRAMES / BUBBLES) % BUBBLE_FRAMES) / BUBBLE_FRAMES;
            double back = tile * (WAKE_START + WAKE_LENGTH * age);
            double side = tile * WAKE_WIDTH * Math.sin(i * 2.4) * (0.5 + age);
            int x = (int) Math.round(surface.x - facing.dx() * back + facing.dy() * side);
            int y = (int) Math.round(surface.y - facing.dy() * back * WAKE_LENGTH + facing.dx() * side);
            int size = Math.max(2, (int) Math.round(BUBBLE_SIZE * (1 - age * 0.6)));
            g2.setColor(new Color(255, 255, 255, (int) (RING_ALPHA * (1 - age))));
            g2.fillOval(x - size / 2, y - size / 2, size, size);
        }
    }

    // A ring grows from the swimmer and fades as it goes
    private void drawRing(Graphics2D g2, Point center, int age) {
        float grown = (float) age / RING_FRAMES;
        int width = Math.round(tile * (RING_SMALLEST + RING_GROWTH * grown));
        int height = Math.round(width * RING_HEIGHT);
        g2.setColor(new Color(255, 255, 255, Math.round(RING_ALPHA * (1 - grown))));
        g2.drawOval(center.x - width / 2, center.y - height / 2, width, height);
    }
}
