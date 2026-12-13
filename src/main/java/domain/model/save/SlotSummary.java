package domain.model.save;

import java.util.Objects;

/**
 * What the list of saved games shows about one slot, without loading the game.
 *
 * @param slot        the slot, &gt;= 1
 * @param status      free, saved, or damaged (cannot be loaded); not null
 * @param savedAt     when it was saved, ISO date and time (2026-12-12T18:30:00); "" if not saved
 * @param playSeconds time played, &gt;= 0
 * @param level       the player's level, &gt;= 0 (0 if not saved)
 * @param map         number of the map the player is on, &gt;= 0
 */
public record SlotSummary(int slot, Status status, String savedAt, long playSeconds, int level, int map) {

    /** What there is in a slot. */
    public enum Status {
        FREE,
        SAVED,
        /** Changed by hand, broken, or saved by a newer version of the game. */
        DAMAGED
    }

    /**
     * @throws IllegalArgumentException if slot is less than 1, or a number is negative
     * @throws NullPointerException     if status or savedAt is null
     */
    public SlotSummary {
        if (slot < 1 || playSeconds < 0 || level < 0 || map < 0) {
            throw new IllegalArgumentException("Impossible slot summary: slot " + slot);
        }
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(savedAt, "savedAt");
    }

    /** @return an empty slot */
    public static SlotSummary free(int slot) {
        return new SlotSummary(slot, Status.FREE, "", 0, 0, 0);
    }

    /** @return a slot whose game cannot be loaded */
    public static SlotSummary damaged(int slot) {
        return new SlotSummary(slot, Status.DAMAGED, "", 0, 0, 0);
    }

    /** @return true if the game in this slot can be loaded */
    public boolean canLoad() {
        return status == Status.SAVED;
    }
}
