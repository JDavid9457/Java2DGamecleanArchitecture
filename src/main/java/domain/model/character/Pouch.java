package domain.model.character;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import domain.model.game.Ammo;

/**
 * What the player carries to throw or shoot: how many stones, bottles and
 * bullets. Each kind has a maximum; what does not fit is left behind.
 */
public final class Pouch {

    private final Map<Ammo, Integer> counts = new EnumMap<>(Ammo.class);

    /**
     * @param kind not null
     * @return how many are carried, 0..kind.max()
     * @throws NullPointerException if kind is null
     */
    public int count(Ammo kind) {
        return counts.getOrDefault(Objects.requireNonNull(kind, "kind"), 0);
    }

    /**
     * Puts some in, up to the maximum.
     *
     * @param kind   not null
     * @param amount &gt;= 0
     * @throws NullPointerException     if kind is null
     * @throws IllegalArgumentException if amount is negative
     */
    public void add(Ammo kind, int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Amount must not be negative: " + amount);
        }
        counts.put(kind, Math.min(kind.max(), count(kind) + amount));
    }

    /**
     * Takes some out (thrown or shot).
     *
     * @param kind   not null
     * @param amount 0..count(kind)
     * @throws NullPointerException     if kind is null
     * @throws IllegalArgumentException if amount is negative or more than carried
     */
    public void use(Ammo kind, int amount) {
        int carried = count(kind);
        if (amount < 0 || amount > carried) {
            throw new IllegalArgumentException("Cannot use " + amount + " of " + carried + " " + kind);
        }
        counts.put(kind, carried - amount);
    }

    /** Empties it: a new game starts with nothing. */
    public void clear() {
        counts.clear();
    }
}
