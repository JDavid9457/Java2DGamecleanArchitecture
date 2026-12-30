package domain.model.game;

/**
 * How loud a sound channel (music or sound effects) plays, in steps from
 * {@link #MIN} (silent) to {@link #MAX} (full). Immutable.
 *
 * @param level the step, from {@link #MIN} to {@link #MAX}
 */
public record Volume(int level) {

    /** Silent. */
    public static final int MIN = 0;
    /** Full volume. */
    public static final int MAX = 10;

    /** Closer than this a sound is heard at its full strength. */
    public static final double FULL_TILES = 5;
    /** From this far on, nothing is heard. */
    public static final double SILENT_TILES = 18;

    /** Volume used the first time the game runs. */
    public static final Volume DEFAULT = new Volume(6);

    /**
     * @throws IllegalArgumentException if level is outside MIN..MAX
     */
    public Volume {
        if (level < MIN || level > MAX) {
            throw new IllegalArgumentException("volume must be " + MIN + ".." + MAX + " but was " + level);
        }
    }

    /**
     * How loud something is heard from afar: full when it is close, quieter the farther it is, and then nothing.
     *
     * @param tiles how far it is, &gt;= 0
     * @return from {@link #MAX} down to {@link #MIN}
     */
    public static Volume heardFrom(double tiles) {
        double faded = (tiles - FULL_TILES) / (SILENT_TILES - FULL_TILES);
        return new Volume((int) Math.round(MAX * (1 - Math.clamp(faded, 0.0, 1.0))));
    }

    /**
     * The volume some steps louder (positive) or quieter (negative). It stops
     * at {@link #MIN} and {@link #MAX} instead of going round.
     *
     * @return the new volume; this one if it is already at the limit
     */
    public Volume step(int steps) {
        int newLevel = Math.clamp((long) level + steps, MIN, MAX);
        return newLevel == level ? this : new Volume(newLevel);
    }

    /** @return true if nothing should be heard */
    public boolean isMuted() {
        return level == MIN;
    }

    /** @return the volume as a fraction of the maximum: 0.0 silent, 1.0 full */
    public double fraction() {
        return (double) level / MAX;
    }
}
