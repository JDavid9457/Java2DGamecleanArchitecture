package domain.model.time;

/**
 * The wind of one moment. It comes in gusts that cross the map, so two trees
 * far from each other do not move at once.
 *
 * @param strength from 0 (still air) to 1 (a storm)
 * @param moment   frames of play since it began to blow, &gt;= 0
 */
public record Wind(float strength, long moment) {

    // The gusts: how fast they come, and how far apart they are
    private static final double GUST_SPEED = 0.035;
    private static final double GUST_ACROSS = 0.45;
    private static final double GUST_DOWN = 0.25;
    // On top of them, everything trembles faster
    private static final double TREMBLE_SPEED = 0.19;
    private static final double TREMBLE_ACROSS = 1.7;
    private static final double TREMBLE_DOWN = 2.3;
    // The three add up to 1
    private static final double ALWAYS = 0.3;
    private static final double GUST = 0.5;
    private static final double TREMBLE = 0.2;

    /** @throws IllegalArgumentException if strength is not 0..1 or moment is negative */
    public Wind {
        if (strength < 0f || strength > 1f) {
            throw new IllegalArgumentException("strength must be 0..1 but was " + strength);
        }
        if (moment < 0) {
            throw new IllegalArgumentException("moment must be >= 0 but was " + moment);
        }
    }

    /**
     * How much it bends what grows in a tile. It blows to the left, like the rain falls.
     *
     * @param col column of the tile
     * @param row row of the tile
     * @return from -1 (all it can, to the left) to 1 (to the right)
     */
    public float leanAt(int col, int row) {
        double gust = Math.sin(moment * GUST_SPEED + col * GUST_ACROSS + row * GUST_DOWN);
        double tremble = Math.sin(moment * TREMBLE_SPEED + col * TREMBLE_ACROSS + row * TREMBLE_DOWN);
        return (float) (-strength * (ALWAYS + GUST * gust + TREMBLE * tremble));
    }
}
