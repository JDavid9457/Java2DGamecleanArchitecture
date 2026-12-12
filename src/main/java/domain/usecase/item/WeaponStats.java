package domain.usecase.item;

import domain.model.validation.Preconditions;

/**
 * Numbers of a weapon.
 *
 * @param attackValue   multiplied by the player's strength, &gt;= 0
 * @param reach         side of the square it hits in front of the player, in pixels, &gt;= 1
 * @param knockBackPower how far it pushes a monster back, &gt;= 0
 */
public record WeaponStats(int attackValue, int reach, int knockBackPower) {

    /** @throws IllegalArgumentException if a number is outside its range */
    public WeaponStats {
        Preconditions.requireNonNegative(attackValue, "attackValue");
        Preconditions.requirePositive(reach, "reach");
        Preconditions.requireNonNegative(knockBackPower, "knockBackPower");
    }
}
