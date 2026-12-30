package domain.usecase.time;

import java.util.Objects;

import domain.model.save.SaveSection;
import domain.model.save.gateway.Saveable;
import domain.model.time.Daylight;
import domain.model.time.TimeOfDay;
import domain.usecase.save.PlayTimeUseCase;

/**
 * The clock of the game's world: one second of play is one minute of the
 * day, so a whole day lasts 24 minutes. It only moves while playing (menus,
 * dialogues and saving stop it) and is kept in saved games.
 */
public class GameClockUseCase implements Saveable {

    /** A new game starts in the morning. */
    public static final TimeOfDay START = TimeOfDay.of(8, 0);
    /** Frames of play for one minute of the day: one second. */
    public static final int FRAMES_PER_MINUTE = PlayTimeUseCase.FRAMES_PER_SECOND;

    static final String KEY = "clock";
    static final String MINUTE = "minute";

    private TimeOfDay time = START;
    private int frames;
    private Daylight daylight = Daylight.at(START);

    /** One frame of play went by. */
    public void tick() {
        frames++;
        if (frames >= FRAMES_PER_MINUTE) {
            frames = 0;
            setTime(time.plusMinutes(1));
        }
    }

    /** @return the time of day now */
    public TimeOfDay time() {
        return time;
    }

    /** @return how the world looks now; worked out once a minute */
    public Daylight daylight() {
        return daylight;
    }

    /**
     * Moves the clock forward (for testing the day, or sleeping).
     *
     * @param minutes &gt;= 0
     * @throws IllegalArgumentException if minutes is negative
     */
    public void advance(int minutes) {
        if (minutes < 0) {
            throw new IllegalArgumentException("The clock does not go back: " + minutes);
        }
        setTime(time.plusMinutes(minutes));
    }

    /** A new game: back to the morning. */
    public void reset() {
        frames = 0;
        setTime(START);
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public void writeTo(SaveSection out) {
        out.putInt(MINUTE, time.minuteOfDay());
    }

    /** An older save without the clock starts in the morning; an impossible minute too. */
    @Override
    public void readFrom(SaveSection in) {
        int minute = in.getInt(MINUTE, START.minuteOfDay());
        frames = 0;
        setTime(minute >= 0 && minute < TimeOfDay.MINUTES_PER_DAY ? new TimeOfDay(minute) : START);
    }

    private void setTime(TimeOfDay time) {
        this.time = Objects.requireNonNull(time, "time");
        daylight = Daylight.at(time);
    }
}
