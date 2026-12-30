package domain.model.character;

import domain.model.time.MealTime;
import domain.model.time.TimeOfDay;

/**
 * How long someone has been waiting for their meal. They get hungry at each
 * {@link MealTime} and it goes away by eating anything. After some hours
 * without food they are starving, and from then on they grow weaker every hour.
 */
public final class Hunger {

    /** Minutes of the game's day someone can be hungry before starving: three hours. */
    public static final int STARVING_AFTER = 3 * TimeOfDay.MINUTES_PER_HOUR;
    /** Not hungry: also what a saved game says. */
    public static final int SATISFIED = -1;

    /** What one minute changed. */
    public enum Change {
        /** Nothing new. */
        NONE,
        /** It is time to eat. */
        HUNGRY,
        /** It has been too long. */
        STARVING,
        /** Another hour of starving. */
        WEAKER
    }

    private int waited = SATISFIED;

    /**
     * One minute of the game's day went by.
     *
     * @param now the time it is now, not null
     * @return what changed, never null
     */
    public Change minute(TimeOfDay now) {
        if (!isHungry()) {
            if (MealTime.beginningAt(now).isEmpty()) {
                return Change.NONE;
            }
            waited = 0;
            return Change.HUNGRY;
        }
        waited++;
        if (waited == STARVING_AFTER) {
            return Change.STARVING;
        }
        boolean anotherHour = waited > STARVING_AFTER && waited % TimeOfDay.MINUTES_PER_HOUR == 0;
        return anotherHour ? Change.WEAKER : Change.NONE;
    }

    /** They have eaten: until the next meal. */
    public void eat() {
        waited = SATISFIED;
    }

    /** @return true from the hour of a meal until they eat */
    public boolean isHungry() {
        return waited >= 0;
    }

    /** @return true after too many hours without eating */
    public boolean isStarving() {
        return waited >= STARVING_AFTER;
    }

    /** @return minutes they have been hungry, or {@link #SATISFIED} */
    public int waited() {
        return waited;
    }

    /** @return how hungry they are, from 0 (not at all) to 1 (starving) */
    public double level() {
        return Math.clamp((waited + 1.0) / STARVING_AFTER, 0, 1);
    }

    /**
     * As it was in a saved game.
     *
     * @param minutes what {@link #waited()} said; anything below 0 is not hungry
     */
    public void restore(int minutes) {
        waited = Math.max(SATISFIED, minutes);
    }
}
