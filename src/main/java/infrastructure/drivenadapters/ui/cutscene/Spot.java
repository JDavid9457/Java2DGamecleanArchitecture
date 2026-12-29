package infrastructure.drivenadapters.ui.cutscene;

/**
 * A place on the screen, or a way across it, in tiles.
 *
 * @param col from the left
 * @param row from the top
 */
record Spot(double col, double row) {

    /** @return this place, moved that much */
    Spot plus(double cols, double rows) {
        return new Spot(col + cols, row + rows);
    }
}
