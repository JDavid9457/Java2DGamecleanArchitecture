package domain.model.rules;

/**
 * Contract for how attack, defense and damage are calculated.
 * Pure rules: no images, sounds or game objects involved.
 */
public interface CombatRules {

    /**
     * Damage dealt by one hit.
     *
     * @param attack  attacker's attack power, &gt;= 0
     * @param defense defender's defense power, &gt;= 0
     * @return the damage, never negative (a strong defense blocks the hit completely)
     * @throws IllegalArgumentException if attack or defense is negative
     */
    int damage(int attack, int defense);

    /**
     * Attack power of a character with a weapon.
     *
     * @param strength          character strength, &gt;= 0
     * @param weaponAttackValue attack value of the equipped weapon, &gt;= 0
     * @return the attack power, &gt;= 0
     * @throws IllegalArgumentException if a value is negative
     */
    int attackPower(int strength, int weaponAttackValue);

    /**
     * Defense power of a character with a shield.
     *
     * @param dexterity          character dexterity, &gt;= 0
     * @param shieldDefenseValue defense value of the equipped shield, &gt;= 0
     * @return the defense power, &gt;= 0
     * @throws IllegalArgumentException if a value is negative
     */
    int defensePower(int dexterity, int shieldDefenseValue);
}
