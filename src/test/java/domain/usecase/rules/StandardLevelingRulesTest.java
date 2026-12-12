package domain.usecase.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.character.CharacterProgress;
import domain.model.character.CoreStats;
import domain.model.character.Experience;
import domain.model.rules.LevelingRules;
import org.junit.jupiter.api.Test;

class StandardLevelingRulesTest {

    private final LevelingRules rules = new StandardLevelingRules();

    private static CharacterProgress progress(int exp, int nextLevelExp) {
        return new CharacterProgress(new Experience(1, exp, nextLevelExp), new CoreStats(6, 1, 1));
    }

    @Test
    void canLevelUpOnlyWithEnoughExperience() {
        assertFalse(rules.canLevelUp(progress(4, 5)));
        assertTrue(rules.canLevelUp(progress(5, 5)));
        assertTrue(rules.canLevelUp(progress(9, 5)));
    }

    @Test
    void levelUpImprovesLevelAndStats() {
        CharacterProgress after = rules.levelUp(progress(5, 5));

        assertEquals(new Experience(2, 5, 10), after.experience());
        assertEquals(new CoreStats(8, 2, 2), after.stats());
    }

    @Test
    void levelUpDoesNotModifyTheOriginal() {
        CharacterProgress before = progress(5, 5);
        rules.levelUp(before);

        assertEquals(progress(5, 5), before);
    }

    @Test
    void levelUpWithoutEnoughExperienceIsRejected() {
        CharacterProgress notReady = progress(1, 5);
        assertThrows(IllegalArgumentException.class, () -> rules.levelUp(notReady));
    }

    @Test
    void nullProgressIsRejected() {
        assertThrows(NullPointerException.class, () -> rules.canLevelUp(null));
    }

    @Test
    void invalidProgressCannotBeCreated() {
        assertThrows(IllegalArgumentException.class, () -> new Experience(0, 0, 5));
        assertThrows(IllegalArgumentException.class, () -> new CoreStats(0, 1, 1));
    }
}
