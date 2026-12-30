package infrastructure.drivenadapters.render;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Point;

import domain.usecase.entity.DazeUseCase;

/**
 * What is drawn over the head of a dazed entity, in pixels as big as the
 * game's (a sixteenth of a tile): knocked out, three little stars go round
 * and a "Z" floats up; dizzy, a purple spiral turns.
 */
final class DazeEffect {

    private static final int PIXELS_PER_TILE = 16;
    private static final long NANOS_PER_FRAME = 16_666_667L;
    // Stars: three of them on a flat circle over the head
    private static final int STARS = 3;
    private static final double STAR_SPEED = 0.08;
    private static final double ORBIT_WIDTH = 0.38;
    private static final double ORBIT_HEIGHT = 0.12;
    private static final Color STAR = new Color(250, 210, 40);
    private static final Color STAR_SHINE = new Color(255, 250, 200);
    private static final Color OUTLINE = new Color(60, 40, 10);
    // The "Z" rises half a tile in a second, then starts again
    private static final int Z_FRAMES = 60;
    private static final double Z_RISE = 0.5;
    private static final String[] Z = { "####", "..#.", ".#..", "####" };
    // Spiral: points along a turning curve, darker outside
    private static final int SPIRAL_POINTS = 26;
    private static final double SPIRAL_TURN = 0.42;
    private static final double SPIRAL_SPEED = 0.15;
    private static final double SPIRAL_GROWTH = 0.33;
    private static final Color SPIRAL_OUT = new Color(120, 50, 170);
    private static final Color SPIRAL_IN = new Color(220, 170, 255);

    private final Graphics2D g2;
    private final int tile;
    private final int pixel;
    private final long frame;

    private DazeEffect(Graphics2D g2, int tile) {
        this.g2 = g2;
        this.tile = tile;
        this.pixel = Math.max(1, tile / PIXELS_PER_TILE);
        this.frame = System.nanoTime() / NANOS_PER_FRAME;
    }

    /**
     * @param kind how the entity is dazed
     * @param at   top left of the entity on screen
     * @param tile tile size in pixels
     */
    static void draw(Graphics2D g2, DazeUseCase.Kind kind, Point at, int tile) {
        new DazeEffect(g2, tile).over(kind, at.x, at.y);
    }

    private void over(DazeUseCase.Kind kind, int x, int y) {
        int centerX = x + tile / 2;
        int centerY = y + pixel;
        if (kind == DazeUseCase.Kind.KNOCKED_OUT) {
            drawStars(centerX, centerY);
            drawZ(x + tile - 3 * pixel, centerY - 2 * pixel);
        } else if (kind == DazeUseCase.Kind.DIZZY) {
            drawSpiral(centerX, centerY);
        }
    }

    private void drawStars(int centerX, int centerY) {
        for (int star = 0; star < STARS; star++) {
            double angle = frame * STAR_SPEED + star * 2 * Math.PI / STARS;
            int sx = centerX + (int) Math.round(Math.cos(angle) * tile * ORBIT_WIDTH);
            int sy = centerY + (int) Math.round(Math.sin(angle) * tile * ORBIT_HEIGHT);
            drawStar(sx, sy);
        }
    }

    // A little cross of pixels with a bright middle and a dark edge
    private void drawStar(int x, int y) {
        g2.setColor(OUTLINE);
        g2.fillRect(x - 2 * pixel, y - pixel, 5 * pixel, 3 * pixel);
        g2.fillRect(x - pixel, y - 2 * pixel, 3 * pixel, 5 * pixel);
        g2.setColor(STAR);
        g2.fillRect(x - pixel, y, 3 * pixel, pixel);
        g2.fillRect(x, y - pixel, pixel, 3 * pixel);
        g2.setColor(STAR_SHINE);
        g2.fillRect(x, y, pixel, pixel);
    }

    private void drawZ(int x, int y) {
        int step = (int) (frame % Z_FRAMES);
        int top = y - (int) Math.round(step * PIXELS_PER_TILE * pixel * Z_RISE / Z_FRAMES);
        Composite before = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f - (float) step / Z_FRAMES));
        for (int row = 0; row < Z.length; row++) {
            for (int col = 0; col < Z[row].length(); col++) {
                if (Z[row].charAt(col) == '#') {
                    g2.setColor(OUTLINE);
                    g2.fillRect(x + col * pixel + 1, top + row * pixel + 1, pixel, pixel);
                    g2.setColor(Color.white);
                    g2.fillRect(x + col * pixel, top + row * pixel, pixel, pixel);
                }
            }
        }
        g2.setComposite(before);
    }

    private void drawSpiral(int centerX, int centerY) {
        for (int point = 0; point < SPIRAL_POINTS; point++) {
            double angle = -frame * SPIRAL_SPEED + point * SPIRAL_TURN;
            double radius = point * pixel * SPIRAL_GROWTH;
            int px = centerX + (int) Math.round(Math.cos(angle) * radius);
            int py = centerY + (int) Math.round(Math.sin(angle) * radius / 2);
            g2.setColor(mix(SPIRAL_IN, SPIRAL_OUT, (double) point / SPIRAL_POINTS));
            g2.fillRect(px, py, pixel, pixel);
        }
    }

    private static Color mix(Color from, Color to, double amount) {
        return new Color(
                (int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * amount),
                (int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * amount),
                (int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * amount));
    }
}
