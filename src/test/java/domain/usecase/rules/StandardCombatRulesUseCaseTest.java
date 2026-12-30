package domain.usecase.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.model.rules.gateway.CombatRules;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StandardCombatRulesUseCaseTest {

    private final CombatRules rules = new StandardCombatRulesUseCase();

    @ParameterizedTest(name = "attack {0} vs defense {1} -> {2} damage")
    @CsvSource({ "5, 2, 3", "1, 0, 1", "2, 2, 0", "1, 5, 0", "0, 0, 0" })
    void damageIsAttackMinusDefenseButNeverNegative(int attack, int defense, int expected) {
        assertEquals(expected, rules.damage(attack, defense));
    }

    @ParameterizedTest(name = "attack {0} vs player defense {1} -> {2} damage")
    @CsvSource({ "5, 1, 4", "3, 1, 2", "2, 1, 1", "2, 7, 1", "3, 14, 2", "5, 14, 3", "1, 1, 1", "0, 7, 0" })
    void thePlayersDefenseStopsHalfOfTheHitAtMost(int attack, int defense, int expected) {
        assertEquals(expected, rules.damageToPlayer(attack, defense));
    }

    @Test
    void damageToPlayerRejectsNegativeValues() {
        assertThrows(IllegalArgumentException.class, () -> rules.damageToPlayer(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> rules.damageToPlayer(0, -1));
    }

    @Test
    void damageRejectsNegativeValues() {
        assertThrows(IllegalArgumentException.class, () -> rules.damage(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> rules.damage(0, -1));
    }

    @Test
    void attackPowerIsStrengthTimesWeaponValue() {
        assertEquals(6, rules.attackPower(2, 3));
    }

    @Test
    void defensePowerIsDexterityTimesShieldValue() {
        assertEquals(4, rules.defensePower(4, 1));
    }

    @Test
    void powersRejectNegativeValues() {
        assertThrows(IllegalArgumentException.class, () -> rules.attackPower(-1, 1));
        assertThrows(IllegalArgumentException.class, () -> rules.defensePower(1, -1));
    }
}
