package infrastructure.drivenadapters.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

import domain.model.hack.PulseWave;

/**
 * A signal as an oscilloscope shows it: the wave travels to the left while a
 * spark runs over it to the right, leaving a trail. While both signals are not
 * alike, the one of the player trembles.
 */
class PulseTrace {

    /**
     * How a signal looks.
     *
     * @param color   its line, not null
     * @param noise   how much it trembles, in pixels; 0 is not at all
     * @param glowing true if it shines
     */
    record Look(Color color, double noise, boolean glowing) {
    }

    // How the numbers of the dials look: the waves across the graph, and the empty rim over the tallest one
    private static final double FEWEST_WAVES = 1;
    private static final double WAVES_PER_STEP = 0.08;
    private static final int RIM = 8;
    private static final int STEP = 2;

    /** Frames a whole wave takes to pass. */
    private static final int WAVE_FRAMES = 75;
    /** Frames the spark takes to cross the graph. */
    private static final int SPARK_FRAMES = 95;
    private static final int TRAIL = 130;
    private static final int TRAIL_PARTS = 5;
    private static final int SPARK = 7;
    private static final Color SPARK_COLOR = new Color(225, 255, 235);
    private static final int HALO_ALPHA = 55;
    // The trembling changes a few times a second, not every frame
    private static final int NOISE_FRAMES = 3;

    private final Rectangle area;

    /** @param area the graph, not null */
    PulseTrace(Rectangle area) {
        this.area = area;
    }

    /**
     * @param wave  the signal, not null
     * @param look  how it looks, not null
     * @param frame how long it has been moving
     */
    void draw(Graphics2D g2, PulseWave wave, Look look, int frame) {
        Path2D line = line(wave, look, frame, new int[] { 0, area.width });
        if (look.glowing()) {
            g2.setColor(new Color(look.color().getRed(), look.color().getGreen(), look.color().getBlue(), HALO_ALPHA));
            g2.setStroke(new BasicStroke(9f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            g2.draw(line);
        }
        g2.setColor(look.color());
        g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.draw(line);
        drawSpark(g2, wave, look, frame);
    }

    // Brighter the nearer to the spark: each part of the trail is drawn over the longer ones
    private void drawSpark(Graphics2D g2, PulseWave wave, Look look, int frame) {
        int head = frame % SPARK_FRAMES * area.width / SPARK_FRAMES;
        g2.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(new Color(SPARK_COLOR.getRed(), SPARK_COLOR.getGreen(), SPARK_COLOR.getBlue(), HALO_ALPHA));
        for (int part = TRAIL_PARTS; part > 0; part--) {
            int tail = Math.max(0, head - TRAIL * part / TRAIL_PARTS);
            g2.draw(line(wave, look, frame, new int[] { tail, head }));
        }
        g2.setColor(SPARK_COLOR);
        g2.fill(new Ellipse2D.Double(area.x + head - SPARK / 2.0, height(wave, look, frame, head) - SPARK / 2.0,
                SPARK, SPARK));
    }

    // The piece of the wave between two places of the graph
    private Path2D line(PulseWave wave, Look look, int frame, int[] ends) {
        Path2D line = new Path2D.Double();
        line.moveTo((double) area.x + ends[0], height(wave, look, frame, ends[0]));
        for (int x = ends[0] - ends[0] % STEP + STEP; x <= ends[1]; x += STEP) {
            line.lineTo((double) area.x + x, height(wave, look, frame, x));
        }
        return line;
    }

    private double height(PulseWave wave, Look look, int frame, int x) {
        double waves = (FEWEST_WAVES + wave.frequency() * WAVES_PER_STEP) * x / area.width;
        double turn = 2 * Math.PI * (waves + (double) frame / WAVE_FRAMES);
        double tall = (area.height / 2.0 - RIM) * wave.amplitude() / PulseWave.MAX;
        return area.getCenterY() + tall * Math.sin(turn) + look.noise() * noiseAt(x / STEP, frame / NOISE_FRAMES);
    }

    // From -1 to 1, without order but always the same for the same place and moment
    private static double noiseAt(int place, int moment) {
        double mixed = Math.sin(place * 12.9898 + moment * 78.233) * 43758.5453;
        return 2 * (mixed - Math.floor(mixed)) - 1;
    }
}
