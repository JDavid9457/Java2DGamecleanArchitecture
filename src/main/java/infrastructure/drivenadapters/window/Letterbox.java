package infrastructure.drivenadapters.window;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.Optional;

/**
 * Fits the game picture inside a panel of another shape without stretching
 * it: the picture is made as big as fits and centred, and the rest of the
 * panel is left for black bars (at the sides or above and below).
 */
public final class Letterbox {

    private Letterbox() {
    }

    /**
     * @param panelWidth  width of the panel, 0 or more
     * @param panelHeight height of the panel, 0 or more
     * @param gameWidth   width of the game picture, more than 0
     * @param gameHeight  height of the game picture, more than 0
     * @return where to draw the picture in the panel; empty if the panel has no size
     * @throws IllegalArgumentException if a size is negative or the game size is 0
     */
    public static Rectangle fit(int panelWidth, int panelHeight, int gameWidth, int gameHeight) {
        if (panelWidth < 0 || panelHeight < 0 || gameWidth <= 0 || gameHeight <= 0) {
            throw new IllegalArgumentException("Bad sizes: panel " + panelWidth + "x" + panelHeight
                    + ", game " + gameWidth + "x" + gameHeight);
        }
        double scale = Math.min((double) panelWidth / gameWidth, (double) panelHeight / gameHeight);
        int width = (int) Math.round(gameWidth * scale);
        int height = (int) Math.round(gameHeight * scale);
        return new Rectangle((panelWidth - width) / 2, (panelHeight - height) / 2, width, height);
    }

    /**
     * The opposite of drawing: which point of the game picture is under a
     * point of the panel (for the mouse).
     *
     * @param panelPoint a point of the panel, not null
     * @param picture    where the picture is drawn, as {@link #fit} returns it; not null
     * @param gameWidth  width of the game picture, more than 0
     * @param gameHeight height of the game picture, more than 0
     * @return the point in game pixels, or empty if it is on the black bars
     */
    public static Optional<Point> toGame(Point panelPoint, Rectangle picture, int gameWidth, int gameHeight) {
        if (!picture.contains(panelPoint)) {
            return Optional.empty();
        }
        int x = (int) ((long) (panelPoint.x - picture.x) * gameWidth / picture.width);
        int y = (int) ((long) (panelPoint.y - picture.y) * gameHeight / picture.height);
        return Optional.of(new Point(x, y));
    }
}
