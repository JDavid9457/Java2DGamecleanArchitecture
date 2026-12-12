package domain.model.validation;

/**
 * Checks used at the start of domain methods to enforce their contracts.
 * A broken precondition is a programming error, so it fails fast with an
 * IllegalArgumentException instead of letting a wrong value spread.
 */
public final class Preconditions {

    private Preconditions() {
    }

    /**
     * Requires value &gt;= 0.
     *
     * @param value the value to check
     * @param name  the parameter name, used in the error message
     * @return the same value, so it can be used inline
     * @throws IllegalArgumentException if value is negative
     */
    public static int requireNonNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be >= 0 but was " + value);
        }
        return value;
    }

    /**
     * Requires value &gt;= 1.
     *
     * @param value the value to check
     * @param name  the parameter name, used in the error message
     * @return the same value, so it can be used inline
     * @throws IllegalArgumentException if value is zero or negative
     */
    public static int requirePositive(int value, String name) {
        if (value < 1) {
            throw new IllegalArgumentException(name + " must be >= 1 but was " + value);
        }
        return value;
    }
}
