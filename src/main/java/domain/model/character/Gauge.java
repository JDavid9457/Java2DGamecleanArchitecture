package domain.model.character;

/**
 * A value between 0 and a maximum, such as life or mana. Every change keeps
 * it inside that range: draining below 0 leaves it at 0 and restoring above
 * the maximum leaves it full.
 */
public class Gauge {

    private int max;
    private int current;

    /**
     * Starts full.
     *
     * @param max maximum value, &gt;= 0
     * @throws IllegalArgumentException if max is negative
     */
    public Gauge(int max) {
        resetTo(max);
    }

    public int current() {
        return current;
    }

    public int max() {
        return max;
    }

    /** True when nothing is left. */
    public boolean isEmpty() {
        return current == 0;
    }

    /**
     * @param amount &gt;= 0
     * @return true if at least that much is left
     * @throws IllegalArgumentException if amount is negative
     */
    public boolean hasAtLeast(int amount) {
        return current >= requireNotNegative(amount, "amount");
    }

    /**
     * Takes some away, never going below 0.
     *
     * @param amount &gt;= 0
     * @throws IllegalArgumentException if amount is negative
     */
    public void drain(int amount) {
        current = Math.max(0, current - requireNotNegative(amount, "amount"));
    }

    /**
     * Gives some back, never going above the maximum.
     *
     * @param amount &gt;= 0
     * @throws IllegalArgumentException if amount is negative
     */
    public void restore(int amount) {
        current = Math.min(max, current + requireNotNegative(amount, "amount"));
    }

    /** Back to the maximum. */
    public void refill() {
        current = max;
    }

    /**
     * Changes the maximum and keeps the current value (lowered if it no longer fits).
     *
     * @param newMax &gt;= 0
     * @throws IllegalArgumentException if newMax is negative
     */
    public void changeMax(int newMax) {
        max = requireNotNegative(newMax, "max");
        current = Math.min(current, max);
    }

    /**
     * New maximum, and full.
     *
     * @param newMax &gt;= 0
     * @throws IllegalArgumentException if newMax is negative
     */
    public final void resetTo(int newMax) {
        max = requireNotNegative(newMax, "max");
        current = max;
    }

    private static int requireNotNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be >= 0: " + value);
        }
        return value;
    }
}
