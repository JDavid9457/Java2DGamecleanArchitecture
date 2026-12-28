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

    // How strong it usually is at some hours: the sun warms the ground and the wind comes at
    // noon, is strongest in the afternoon, blows again after sunset and dies down at night
    private static final int[] HOURS = { 0, 8, 11, 13, 16, 18, 20, 22, 24 };
    private static final float[] USUAL = { 0f, 0f, 0.25f, 0.6f, 0.7f, 0.35f, 0.5f, 0.1f, 0f };
    // It does not blow all the time: it comes for a while and stops
    private static final double SPELL_SPEED = 0.0023;
    private static final double OTHER_SPELL_SPEED = 0.0041;
    private static final double OTHER_SPELL = 0.6;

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
     * The wind of a day without rain: some hours are windy, and even then it
     * blows for a while and stops.
     *
     * @param time   the hour, not null
     * @param moment frames of play, &gt;= 0
     * @return the wind of that moment, never null
     */
    public static Wind onADryDay(TimeOfDay time, long moment) {
        double spell = Math.sin(moment * SPELL_SPEED) + OTHER_SPELL * Math.sin(moment * OTHER_SPELL_SPEED);
        return new Wind(usualAt(time) * (float) Math.clamp(spell, 0.0, 1.0), moment);
    }

    /**
     * @param time not null
     * @return how strong it gets at that hour if it blows, 0 to 1
     */
    public static float usualAt(TimeOfDay time) {
        float hour = (float) time.minuteOfDay() / TimeOfDay.MINUTES_PER_HOUR;
        int next = 1;
        while (hour >= HOURS[next]) {
            next++;
        }
        float way = (hour - HOURS[next - 1]) / (HOURS[next] - HOURS[next - 1]);
        return USUAL[next - 1] + (USUAL[next] - USUAL[next - 1]) * way;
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
