package domain.model.character;

import static domain.model.validation.Preconditions.requireNonNegative;
import static domain.model.validation.Preconditions.requirePositive;

/**
 * Level and experience of a character. Immutable.
 *
 * @param level        current level, &gt;= 1
 * @param exp          experience collected so far, &gt;= 0
 * @param nextLevelExp experience needed to reach the next level, &gt;= 1
 */
public record Experience(int level, int exp, int nextLevelExp) {

    /**
     * @throws IllegalArgumentException if a value is outside its allowed range
     */
    public Experience {
        requirePositive(level, "level");
        requireNonNegative(exp, "exp");
        requirePositive(nextLevelExp, "nextLevelExp");
    }

    /** @return true when enough experience has been collected for the next level */
    public boolean isReadyToLevelUp() {
        return exp >= nextLevelExp;
    }
}
