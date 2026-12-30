package domain.usecase.save;

import domain.model.save.SaveSection;
import domain.model.save.gateway.Saveable;

/**
 * How long the current game has been played, counted in frames of play
 * (menus and pauses do not count). Kept in saved games so the load list can
 * show it.
 */
public class PlayTimeUseCase implements Saveable {

    /** Frames per second of the game loop. */
    public static final int FRAMES_PER_SECOND = 60;

    /** Also read by the list of saved games. */
    public static final String KEY = "playTime";
    /** Also read by the list of saved games. */
    public static final String SECONDS = "seconds";

    private long frames;

    /** One frame of play went by. */
    public void tick() {
        frames++;
    }

    /** A new game: back to zero. */
    public void reset() {
        frames = 0;
    }

    /** @return whole seconds played, &gt;= 0 */
    public long seconds() {
        return frames / FRAMES_PER_SECOND;
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public void writeTo(SaveSection out) {
        out.putInt(SECONDS, (int) Math.min(seconds(), Integer.MAX_VALUE));
    }

    /** An older save without the time starts counting from zero; a negative time is treated as zero. */
    @Override
    public void readFrom(SaveSection in) {
        frames = Math.max(0L, in.getInt(SECONDS, 0)) * FRAMES_PER_SECOND;
    }

    /**
     * @param seconds &gt;= 0
     * @return the time as "h:mm:ss", for example 1:05:09
     */
    public static String format(long seconds) {
        if (seconds < 0) {
            throw new IllegalArgumentException("seconds must be >= 0 but was " + seconds);
        }
        return String.format("%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }
}
