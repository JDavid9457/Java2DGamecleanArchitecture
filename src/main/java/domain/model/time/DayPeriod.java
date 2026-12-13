package domain.model.time;

/** The parts of the game's day, each from its starting hour to the next one's. */
public enum DayPeriod {
    /** 05:00 to 07:00: the sky gets lighter. */
    DAWN(5),
    /** 07:00 to 17:00: full light. */
    DAY(7),
    /** 17:00 to 20:00: the light turns orange and fades. */
    DUSK(17),
    /** 20:00 to 05:00: dark, only the light the player carries. */
    NIGHT(20);

    private final int startHour;

    DayPeriod(int startHour) {
        this.startHour = startHour;
    }

    /** @return the hour this part of the day starts at, 0..23 */
    public int startHour() {
        return startHour;
    }

    /**
     * @param time not null
     * @return the part of the day that time falls in
     */
    public static DayPeriod of(TimeOfDay time) {
        int hour = time.hour();
        if (hour >= NIGHT.startHour || hour < DAWN.startHour) {
            return NIGHT;
        }
        if (hour >= DUSK.startHour) {
            return DUSK;
        }
        return hour >= DAY.startHour ? DAY : DAWN;
    }
}
