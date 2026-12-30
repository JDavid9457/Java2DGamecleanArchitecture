package domain.usecase.rules;

import java.util.Objects;

import domain.model.character.CharacterProgress;
import domain.model.character.CoreStats;
import domain.model.character.Experience;
import domain.model.rules.gateway.LevelingRules;

/**
 * Each level up: +1 level, the experience needed doubles, +2 max life
 * (one heart, up to six hearts), +1 strength and +1 dexterity. Experience is cumulative,
 * it is not reset.
 */
public class StandardLevelingRulesUseCase implements LevelingRules {

    private static final int LIFE_PER_LEVEL = 2;
    /** The most life there can be: six hearts. */
    public static final int MAX_LIFE = 12;
    private static final int STAT_PER_LEVEL = 1;
    private static final int EXP_GROWTH_FACTOR = 2;

    @Override
    public boolean canLevelUp(CharacterProgress progress) {
        Objects.requireNonNull(progress, "progress");
        return progress.experience().isReadyToLevelUp();
    }

    @Override
    public CharacterProgress levelUp(CharacterProgress progress) {
        if (!canLevelUp(progress)) {
            throw new IllegalArgumentException("Not enough experience to level up: " + progress.experience());
        }
        return new CharacterProgress(nextExperience(progress.experience()), strongerStats(progress.stats()));
    }

    private Experience nextExperience(Experience current) {
        return new Experience(current.level() + 1, current.exp(), current.nextLevelExp() * EXP_GROWTH_FACTOR);
    }

    private CoreStats strongerStats(CoreStats current) {
        return new CoreStats(
                Math.min(MAX_LIFE, current.maxLife() + LIFE_PER_LEVEL),
                current.strength() + STAT_PER_LEVEL,
                current.dexterity() + STAT_PER_LEVEL);
    }
}
