package domain.usecase.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.rules.gateway.DifficultyRules;
import org.junit.jupiter.api.Test;

class StandardDifficultyRulesUseCaseTest {

    private final DifficultyRules rules = new StandardDifficultyRulesUseCase();

    @Test
    void atLevelOneEverythingIsAsItIs() {
        assertEquals(12, rules.lifeAt(12, 1));
        assertEquals(3, rules.attackAt(3, 1));
        assertEquals(8, rules.forceAt(8, 1));
        assertEquals(5, rules.expAt(5, 1));
    }

    @Test
    void eachLevelMakesThemHarder() {
        for (int level = 2; level < 12; level++) {
            assertTrue(rules.lifeAt(12, level) > rules.lifeAt(12, level - 1));
            assertTrue(rules.attackAt(3, level) >= rules.attackAt(3, level - 1));
            assertTrue(rules.expAt(5, level) >= rules.expAt(5, level - 1));
        }
        assertEquals(79, rules.lifeAt(12, 8));
    }

    @Test
    void theirAttackGrowsOnlySoFarAndWhatDoesNotHurtNeverWill() {
        assertEquals(7, rules.attackAt(3, 40));
        assertEquals(0, rules.attackAt(0, 40));
    }

    @Test
    void thereIsNoLevelZero() {
        assertThrows(IllegalArgumentException.class, () -> rules.lifeAt(12, 0));
    }
}
