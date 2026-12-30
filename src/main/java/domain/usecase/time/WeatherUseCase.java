package domain.usecase.time;

import java.util.Objects;
import java.util.random.RandomGenerator;

import domain.model.time.TimeOfDay;
import domain.model.time.Wind;
import domain.usecase.save.PlayTimeUseCase;

/**
 * The weather of the world: clear spells and showers take turns, each of a
 * random length. The rain comes and goes little by little: its
 * {@link #intensity()} grows from 0 to 1 when it starts and falls back to 0
 * when it stops, so the screen does not change at once. It only moves while
 * playing.
 */
public class WeatherUseCase {

    /** What one frame changed. */
    public enum Change {
        /** Nothing new. */
        NONE,
        /** A shower has just begun. */
        STARTED,
        /** The shower has just ended (it still fades out for a moment). */
        STOPPED
    }

    private static final int SECOND = PlayTimeUseCase.FRAMES_PER_SECOND;
    // A game day lasts 24 minutes of play. Rain is rare and comes when it likes:
    // a clear spell lasts 1 to 2 game days, a shower 3 to 6 minutes (3 to 6 game hours)
    private static final int GAME_DAY = 24 * 60 * SECOND;
    static final int CLEAR_MIN = GAME_DAY;
    static final int CLEAR_MAX = 2 * GAME_DAY;
    static final int RAIN_MIN = 3 * 60 * SECOND;
    static final int RAIN_MAX = 6 * 60 * SECOND;
    /** Frames the rain takes to reach full strength, or to fade away. */
    public static final int FADE_FRAMES = 3 * SECOND;

    private final RandomGenerator random;
    private boolean raining;
    private int framesLeft;
    private int strength;
    private long age;

    /**
     * Starts with a clear spell.
     *
     * @param random where the lengths of the spells come from, not null
     * @throws NullPointerException if random is null
     */
    public WeatherUseCase(RandomGenerator random) {
        this.random = Objects.requireNonNull(random, "random");
        framesLeft = between(CLEAR_MIN, CLEAR_MAX);
    }

    /**
     * One frame of play went by.
     *
     * @return whether a shower began or ended in this frame
     */
    public Change tick() {
        age++;
        strength = Math.clamp(strength + (raining ? 1 : -1), 0, FADE_FRAMES);
        framesLeft--;
        if (framesLeft > 0) {
            return Change.NONE;
        }
        if (raining) {
            stopRain();
            return Change.STOPPED;
        }
        startRain(between(RAIN_MIN, RAIN_MAX));
        return Change.STARTED;
    }

    /** @return true while it rains (not while the last drops fade away) */
    public boolean isRaining() {
        return raining;
    }

    /** @return how hard it rains now, from 0 (dry) to 1 (full shower) */
    public float intensity() {
        return (float) strength / FADE_FRAMES;
    }

    /**
     * It always blows while it rains, stronger the harder it rains; with a clear sky, only at some hours.
     *
     * @param time the hour, not null
     * @return the wind of this moment, never null
     */
    public Wind wind(TimeOfDay time) {
        Wind dry = Wind.onADryDay(time, age);
        return new Wind(Math.max(dry.strength(), intensity()), age);
    }

    /**
     * A shower begins now (it still grows little by little).
     *
     * @param frames how long it lasts, &gt;= 1
     * @throws IllegalArgumentException if frames is less than 1
     */
    public void startRain(int frames) {
        if (frames < 1) {
            throw new IllegalArgumentException("A shower lasts at least one frame: " + frames);
        }
        raining = true;
        framesLeft = frames;
    }

    /** The shower ends now and a clear spell begins (the drops fade away). */
    public void stopRain() {
        raining = false;
        framesLeft = between(CLEAR_MIN, CLEAR_MAX);
    }

    /** A new game: clear sky, no drops left. */
    public void reset() {
        stopRain();
        strength = 0;
    }

    private int between(int least, int most) {
        return least + random.nextInt(most - least + 1);
    }
}
