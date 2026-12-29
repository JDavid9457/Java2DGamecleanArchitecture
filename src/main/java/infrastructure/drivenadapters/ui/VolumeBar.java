package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.util.Objects;

import domain.model.game.Volume;
import domain.model.geometry.Box;
import domain.usecase.text.GameText;

/**
 * Horizontal volume slider: one segment per volume step, lit from the left
 * up to the current volume, followed by the volume in percent ("Off" when
 * muted). Only drawing; the volume itself comes from the settings.
 */
public final class VolumeBar {

    private static final int SEGMENT_WIDTH = 14;
    private static final int SEGMENT_GAP = 3;
    private static final int HEIGHT = 24;
    // Space between the last segment and the percent text
    private static final int LABEL_GAP = 12;
    private static final int PERCENT = 100;
    private static final Color LIT = Color.white;
    private static final Color UNLIT = new Color(255, 255, 255, 60);

    private VolumeBar() {
    }

    /** @return width of the segments in pixels, without the percent text */
    public static int barWidth() {
        return Volume.MAX * SEGMENT_WIDTH + (Volume.MAX - 1) * SEGMENT_GAP;
    }

    /**
     * @param at top-left corner of the slider, as given to {@link #draw}; not null
     * @return the segments' area (without the percent text), for the mouse
     */
    public static Box area(Point at) {
        return new Box(at.x, at.y, barWidth(), HEIGHT);
    }

    /**
     * Draws the slider with its top-left corner at {@code at} and the
     * percent text after it, on the same line.
     *
     * @throws NullPointerException if an argument is null
     */
    public static void draw(Graphics2D g2, Point at, Volume volume) {
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(volume, "volume");
        Color previous = g2.getColor();

        for (int step = 0; step < Volume.MAX; step++) {
            g2.setColor(step < volume.level() ? LIT : UNLIT);
            g2.fillRect(at.x + step * (SEGMENT_WIDTH + SEGMENT_GAP), at.y, SEGMENT_WIDTH, HEIGHT);
        }

        g2.setColor(LIT);
        g2.drawString(label(volume), at.x + barWidth() + LABEL_GAP, at.y + HEIGHT);
        g2.setColor(previous);
    }

    /** @return "Off" when muted, otherwise the volume in percent, for example "60%" */
    static String label(Volume volume) {
        if (volume.isMuted()) {
            return GameText.VOLUME_OFF.text();
        }
        return GameText.VOLUME_PERCENT.formatted(volume.level() * PERCENT / Volume.MAX);
    }
}
