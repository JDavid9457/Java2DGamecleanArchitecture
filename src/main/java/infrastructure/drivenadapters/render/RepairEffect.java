package infrastructure.drivenadapters.render;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * What is drawn over a machine while it is being repaired: a soldering iron
 * that goes over it giving off sparks, and at its feet, where no speech bubble
 * covers it, a ring that fills up as it is mended.
 */
final class RepairEffect {

    private static final double NANOS_PER_FRAME = 16_666_667;
    private static final double SWEEP_SPEED = 0.07;
    private static final double SWEEP_TILES = 0.22;
    private static final double TREMBLE_DEGREES = 7;
    private static final int SPARKS = 7;
    private static final int SPARK_FRAMES = 16;
    private static final double SPARK_SPEED = 1.7;
    private static final double GRAVITY = 0.13;
    private static final Color[] SPARK_COLORS = { new Color(255, 250, 220), new Color(255, 210, 90), new Color(255, 130, 40) };
    private static final Color GLOW = new Color(140, 210, 255, 90);
    private static final int RING_SIZE = 22;
    private static final int RING_WIDTH = 5;
    private static final Color RING_BACK = new Color(20, 20, 28, 210);
    private static final Color RING_FILL = new Color(92, 240, 138);
    private static final int WHOLE_TURN = 360;
    private static final int TOP = 90;

    private RepairEffect() {
    }

    /**
     * @param g2   where to draw, not null
     * @param iron the picture of the soldering iron, a tile wide, with its tip at the bottom left, not null
     * @param at   top left of the machine on screen, its head included, not null
     * @param done how much is mended, 0 to 1
     */
    static void draw(Graphics2D g2, BufferedImage iron, Point at, double done) {
        double frame = System.nanoTime() / NANOS_PER_FRAME;
        int tile = iron.getWidth();
        int tipX = (int) Math.round(at.x + tile / 2.0 + Math.sin(frame * SWEEP_SPEED) * tile * SWEEP_TILES);
        int tipY = (int) Math.round(at.y + tile * 0.9 + Math.sin(frame * SWEEP_SPEED * 2) * tile * SWEEP_TILES / 2);
        drawSparks(g2, tipX, tipY, frame);
        AffineTransform before = g2.getTransform();
        g2.rotate(Math.toRadians(TREMBLE_DEGREES) * Math.sin(frame / 2), tipX, tipY);
        g2.drawImage(iron, tipX - tile / 8, tipY - tile + tile / 8, null);
        g2.setTransform(before);
        drawRing(g2, at.x + tile / 2, at.y + tile * 4 / 3 + RING_SIZE, done);
    }

    // Each one falls in its own arc, over and over
    private static void drawSparks(Graphics2D g2, int x, int y, double frame) {
        int glow = 8 + (int) (frame % 6);
        g2.setColor(GLOW);
        g2.fillOval(x - glow, y - glow, glow * 2, glow * 2);
        for (int i = 0; i < SPARKS; i++) {
            double age = (frame + i * SPARK_FRAMES / (double) SPARKS) % SPARK_FRAMES;
            double angle = -Math.PI * (i + 1) / (SPARKS + 1);
            int sparkX = (int) Math.round(x + Math.cos(angle) * SPARK_SPEED * age);
            int sparkY = (int) Math.round(y + Math.sin(angle) * SPARK_SPEED * age + GRAVITY * age * age);
            g2.setColor(SPARK_COLORS[(int) (age * SPARK_COLORS.length / SPARK_FRAMES)]);
            g2.fillRect(sparkX - 1, sparkY - 1, 3, 3);
        }
    }

    private static void drawRing(Graphics2D g2, int centerX, int centerY, double done) {
        Object smooth = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        Stroke before = g2.getStroke();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int x = centerX - RING_SIZE / 2;
        int y = centerY - RING_SIZE / 2;
        g2.setStroke(new BasicStroke(RING_WIDTH + 3f));
        g2.setColor(RING_BACK);
        g2.drawOval(x, y, RING_SIZE, RING_SIZE);
        g2.setStroke(new BasicStroke(RING_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(RING_FILL);
        g2.drawArc(x, y, RING_SIZE, RING_SIZE, TOP, (int) Math.round(-WHOLE_TURN * done));
        g2.setStroke(before);
        if (smooth != null) {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, smooth);
        }
    }
}
