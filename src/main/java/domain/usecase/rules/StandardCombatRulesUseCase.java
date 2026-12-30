package domain.usecase.rules;

import static domain.model.validation.Preconditions.requireNonNegative;

import domain.model.rules.gateway.CombatRules;

/** Combat rules of the game: damage = attack - defense; power = stat x item value. */
public class StandardCombatRulesUseCase implements CombatRules {

    @Override
    public int damage(int attack, int defense) {
        requireNonNegative(attack, "attack");
        requireNonNegative(defense, "defense");
        return Math.max(0, attack - defense);
    }

    // Half of the hit, rounded up, always gets through
    @Override
    public int damageToPlayer(int attack, int defense) {
        return Math.max(damage(attack, defense), Math.ceilDiv(attack, 2));
    }

    @Override
    public int attackPower(int strength, int weaponAttackValue) {
        requireNonNegative(strength, "strength");
        requireNonNegative(weaponAttackValue, "weaponAttackValue");
        return strength * weaponAttackValue;
    }

    @Override
    public int defensePower(int dexterity, int shieldDefenseValue) {
        requireNonNegative(dexterity, "dexterity");
        requireNonNegative(shieldDefenseValue, "shieldDefenseValue");
        return dexterity * shieldDefenseValue;
    }
}
