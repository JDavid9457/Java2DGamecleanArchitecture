package domain.model.time;

/**
 * The shadows the sun casts at a time of day: long and to the left when it has
 * just risen, short at noon, long and to the right at sunset. At night, none.
 *
 * @param lean     how far to the right it falls for each pixel of height; negative, to the left
 * @param length   how long it is, for each pixel of height, &gt;= 0
 * @param strength from 0 (no shadow) to 1 (black)
 */
public record SunShadow(float lean, float length, float strength) {

    /** No sun: at night or indoors. */
    public static final SunShadow NONE = new SunShadow(0f, 0f, 0f);

    private static final int SUNRISE = 6 * TimeOfDay.MINUTES_PER_HOUR;
    private static final int SUNSET = 19 * TimeOfDay.MINUTES_PER_HOUR;
    // The sun moves in steps of this many minutes, so that the same shadow is good for a while
    private static final int STEP_MINUTES = 10;
    private static final float MOST_LEAN = 0.95f;
    private static final float SHORTEST = 0.3f;
    private static final float LONGER = 0.3f;
    private static final float DARKEST = 0.34f;
    // Near sunrise and sunset shadows come and go little by little
    private static final float FADE = 2.5f;

    /** @throws IllegalArgumentException if length is negative or strength is not 0..1 */
    public SunShadow {
        if (length < 0f) {
            throw new IllegalArgumentException("length must be >= 0 but was " + length);
        }
        if (strength < 0f || strength > 1f) {
            throw new IllegalArgumentException("strength must be 0..1 but was " + strength);
        }
    }

    /**
     * @param time not null
     * @return the shadows at that time, never null
     */
    public static SunShadow at(TimeOfDay time) {
        int minute = time.minuteOfDay() / STEP_MINUTES * STEP_MINUTES;
        if (minute <= SUNRISE || minute >= SUNSET) {
            return NONE;
        }
        double way = Math.PI * (minute - SUNRISE) / (SUNSET - SUNRISE);
        float height = (float) Math.sin(way);
        float lean = (float) -Math.cos(way) * MOST_LEAN;
        return new SunShadow(lean, SHORTEST + LONGER * (1 - height), DARKEST * Math.min(1f, height * FADE));
    }

    /**
     * @param part from 0 (all covered) to 1 (clear sky)
     * @return the same shadow with only that part of its strength
     */
    public SunShadow dimmed(float part) {
        return new SunShadow(lean, length, strength * Math.clamp(part, 0f, 1f));
    }

    /** @return true if there is a shadow to be seen */
    public boolean isVisible() {
        return strength > 0f;
    }
}
