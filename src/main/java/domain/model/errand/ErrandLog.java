package domain.model.errand;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/** What the player has been asked to do, and what they have done. */
public class ErrandLog {

    private final Map<ErrandId, ErrandState> states = new EnumMap<>(ErrandId.class);

    /** @return how far that errand has gone, never null */
    public ErrandState state(ErrandId errand) {
        return states.getOrDefault(Objects.requireNonNull(errand, "errand"), ErrandState.NOT_ASKED);
    }

    /** That errand has gone that far. */
    public void set(ErrandId errand, ErrandState state) {
        states.put(Objects.requireNonNull(errand, "errand"), Objects.requireNonNull(state, "state"));
    }

    /** Nobody has asked for anything: a new game. */
    public void clear() {
        states.clear();
    }
}
