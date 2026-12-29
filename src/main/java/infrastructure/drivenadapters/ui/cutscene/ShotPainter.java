package infrastructure.drivenadapters.ui.cutscene;

import java.awt.Graphics2D;

/** Draws one shot of a scene as it is at one moment. */
@FunctionalInterface
interface ShotPainter {

    /**
     * @param t     how much of the shot has gone by, 0..1
     * @param frame frames since it started
     */
    void paint(Graphics2D g2, double t, int frame);
}
