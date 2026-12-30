package domain.usecase.rules;

import static domain.model.validation.Preconditions.requireNonNegative;
import static domain.model.validation.Preconditions.requirePositive;

import domain.model.rules.gateway.DifficultyRules;

/**
 * For each level of the player over the first, enemies have 80% more of their
 * life, every three levels they hit 1 harder (up to 4), and they give a quarter more experience.
 */
public class StandardDifficultyRulesUseCase implements DifficultyRules {

    private static final int WHOLE = 100;
    private static final int LIFE_PERCENT = 80;
    private static final int EXP_PERCENT = 25;
    private static final int LEVELS_PER_ATTACK = 3;
    private static final int MOST_ATTACK = 4;

    @Override
    public int lifeAt(int life, int level) {
        return grown(life, level, LIFE_PERCENT);
    }

    // What hurts nobody goes on hurting nobody
    @Override
    public int attackAt(int attack, int level) {
        if (requireNonNegative(attack, "attack") == 0) {
            return 0;
        }
        return attack + Math.min(MOST_ATTACK, levelsOver(level) / LEVELS_PER_ATTACK);
    }

    @Override
    public int forceAt(int force, int level) {
        return grown(force, level, LIFE_PERCENT);
    }

    @Override
    public int expAt(int exp, int level) {
        return grown(exp, level, EXP_PERCENT);
    }

    private static int grown(int amount, int level, int percent) {
        return requireNonNegative(amount, "amount") * (WHOLE + levelsOver(level) * percent) / WHOLE;
    }

    private static int levelsOver(int level) {
        return requirePositive(level, "level") - 1;
    }
}
