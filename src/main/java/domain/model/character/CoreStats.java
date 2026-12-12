package domain.model.character;

import static domain.model.validation.Preconditions.requireNonNegative;
import static domain.model.validation.Preconditions.requirePositive;

/**
 * Base stats of a character that grow when leveling up. Immutable.
 *
 * @param maxLife   maximum life, &gt;= 1
 * @param strength  strength (multiplies the weapon's attack value), &gt;= 0
 * @param dexterity dexterity (multiplies the shield's defense value), &gt;= 0
 */
public record CoreStats(int maxLife, int strength, int dexterity) {

    /**
     * @throws IllegalArgumentException if a value is outside its allowed range
     */
    public CoreStats {
        requirePositive(maxLife, "maxLife");
        requireNonNegative(strength, "strength");
        requireNonNegative(dexterity, "dexterity");
    }
}
