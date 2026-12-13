package domain.model.time;

/**
 * A time of the game's day, to the minute: 00:00 to 23:59. After 23:59 comes
 * 00:00 again.
 *
 * @param minuteOfDay minutes since midnight, 0..1439
 */
public record TimeOfDay(int minuteOfDay) {

    public static final int MINUTES_PER_HOUR = 60;
    public static final int HOURS_PER_DAY = 24;
    public static final int MINUTES_PER_DAY = MINUTES_PER_HOUR * HOURS_PER_DAY;

    /** @throws IllegalArgumentException if minuteOfDay is not 0..1439 */
    public TimeOfDay {
        if (minuteOfDay < 0 || minuteOfDay >= MINUTES_PER_DAY) {
            throw new IllegalArgumentException("minuteOfDay must be 0.." + (MINUTES_PER_DAY - 1) + " but was " + minuteOfDay);
        }
    }

    /**
     * @param hour   0..23
     * @param minute 0..59
     * @throws IllegalArgumentException if the hour or the minute is out of range
     */
    public static TimeOfDay of(int hour, int minute) {
        if (hour < 0 || hour >= HOURS_PER_DAY || minute < 0 || minute >= MINUTES_PER_HOUR) {
            throw new IllegalArgumentException("Not a time of day: " + hour + ":" + minute);
        }
        return new TimeOfDay(hour * MINUTES_PER_HOUR + minute);
    }

    /**
     * @param minutes how many minutes later; may be negative or more than a day
     * @return the time that many minutes later, going round midnight
     */
    public TimeOfDay plusMinutes(int minutes) {
        return new TimeOfDay(Math.floorMod(minuteOfDay + minutes, MINUTES_PER_DAY));
    }

    /** @return 0..23 */
    public int hour() {
        return minuteOfDay / MINUTES_PER_HOUR;
    }

    /** @return 0..59 */
    public int minute() {
        return minuteOfDay % MINUTES_PER_HOUR;
    }

    /** @return the part of the day this time falls in */
    public DayPeriod period() {
        return DayPeriod.of(this);
    }

    /** @return the time as a digital clock shows it, for example "08:05" */
    @Override
    public String toString() {
        return String.format("%02d:%02d", hour(), minute());
    }
}
