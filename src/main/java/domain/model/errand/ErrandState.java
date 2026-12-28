package domain.model.errand;

/** How far an errand has gone. The names are written in saved games: they must not change. */
public enum ErrandState {
    /** Nobody has asked for it yet. */
    NOT_ASKED,
    /** The player knows what is wanted, and has not brought it. */
    ASKED,
    /** Done and rewarded. */
    DONE
}
