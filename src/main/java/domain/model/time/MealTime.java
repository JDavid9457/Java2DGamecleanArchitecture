package domain.model.time;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/** The hours at which everybody gets hungry. */
public enum MealTime {
    BREAKFAST(TimeOfDay.of(7, 0)),
    LUNCH(TimeOfDay.of(12, 0)),
    DINNER(TimeOfDay.of(19, 0));

    private final TimeOfDay start;

    MealTime(TimeOfDay start) {
        this.start = start;
    }

    /** @return when it begins */
    public TimeOfDay start() {
        return start;
    }

    /**
     * @param time the time, to the minute, not null
     * @return the meal that begins right then, if one does
     */
    public static Optional<MealTime> beginningAt(TimeOfDay time) {
        Objects.requireNonNull(time, "time");
        return Arrays.stream(values()).filter(meal -> meal.start.equals(time)).findFirst();
    }
}
