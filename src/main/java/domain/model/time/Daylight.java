package domain.model.time;

import java.util.List;

/**
 * How the world looks at a time of day: a colored veil over it, from
 * clear (darkness 0) to almost black (darkness 0.75). The light changes
 * a little every minute, never all at once.
 *
 * @param darkness how much the veil covers, 0 (none) to 1 (everything)
 * @param rgb      color of the veil as 0xRRGGBB
 */
public record Daylight(float darkness, int rgb) {

    /** Darkness from which the player's own light shows around them. */
    public static final float PLAYER_LIGHT_FROM = 0.3f;

    private static final int NIGHT_BLUE = 0x0A0F2D;
    private static final int DAWN_PINK = 0x5A2846;
    private static final int DUSK_ORANGE = 0x783C0A;
    private static final float NIGHT = 0.75f;

    // How the day looks at some minutes; in between, it changes evenly
    private record Key(int minute, float darkness, int rgb) {
    }

    private static final List<Key> KEYS = List.of(
            new Key(0, NIGHT, NIGHT_BLUE),
            new Key(5 * 60, NIGHT, NIGHT_BLUE),
            new Key(6 * 60, 0.4f, DAWN_PINK),
            new Key(7 * 60, 0f, DAWN_PINK),
            new Key(17 * 60, 0f, DUSK_ORANGE),
            new Key(18 * 60 + 30, 0.35f, DUSK_ORANGE),
            new Key(20 * 60, NIGHT, NIGHT_BLUE),
            new Key(TimeOfDay.MINUTES_PER_DAY, NIGHT, NIGHT_BLUE));

    /** @throws IllegalArgumentException if darkness is not 0..1 or rgb is not 0..0xFFFFFF */
    public Daylight {
        if (darkness < 0f || darkness > 1f) {
            throw new IllegalArgumentException("darkness must be 0..1 but was " + darkness);
        }
        if (rgb < 0 || rgb > 0xFFFFFF) {
            throw new IllegalArgumentException("rgb must be 0..0xFFFFFF but was " + rgb);
        }
    }

    /**
     * @param time not null
     * @return how the world looks at that time
     */
    public static Daylight at(TimeOfDay time) {
        int minute = time.minuteOfDay();
        int next = 1;
        while (KEYS.get(next).minute() <= minute) {
            next++;
        }
        Key from = KEYS.get(next - 1);
        Key to = KEYS.get(next);
        float t = (minute - from.minute()) / (float) (to.minute() - from.minute());
        return new Daylight(from.darkness() + (to.darkness() - from.darkness()) * t, mix(from.rgb(), to.rgb(), t));
    }

    /** @return true when it is dark enough for the player's light to show */
    public boolean playerLightShows() {
        return darkness >= PLAYER_LIGHT_FROM;
    }

    private static int mix(int from, int to, float t) {
        int red = channel(from >> 16, to >> 16, t);
        int green = channel(from >> 8, to >> 8, t);
        int blue = channel(from, to, t);
        return red << 16 | green << 8 | blue;
    }

    private static int channel(int from, int to, float t) {
        int a = from & 0xFF;
        int b = to & 0xFF;
        return Math.round(a + (b - a) * t);
    }
}
