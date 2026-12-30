package domain.usecase.monster;

import java.util.Objects;

import domain.usecase.monster.gateway.MonsterBrain;

/**
 * A thief: it hunts the player like its hunter brain until it has stolen
 * something; then it does as its runaway brain says, keeping what it took. By
 * default it runs until it is far away, and then just wanders.
 */
public class ThiefBrainUseCase implements MonsterBrain {

    private final MonsterBrain hunter;
    private final MonsterBrain runaway;

    /**
     * @param hunter    what it does while it has stolen nothing, not null
     * @param safeTiles this far from the player it stops running, &gt; 0
     * @throws NullPointerException     if hunter is null
     * @throws IllegalArgumentException if safeTiles is not positive
     */
    public ThiefBrainUseCase(MonsterBrain hunter, double safeTiles) {
        this(hunter, untilFar(safeTiles));
    }

    /**
     * @param hunter  what it does while it has stolen nothing, not null
     * @param runaway what it does with what it stole, not null
     * @throws NullPointerException if one of them is null
     */
    public ThiefBrainUseCase(MonsterBrain hunter, MonsterBrain runaway) {
        this.hunter = Objects.requireNonNull(hunter, "hunter");
        this.runaway = Objects.requireNonNull(runaway, "runaway");
    }

    private static MonsterBrain untilFar(double safeTiles) {
        if (safeTiles <= 0) {
            throw new IllegalArgumentException("safeTiles must be > 0 but was " + safeTiles);
        }
        return monsterUseCase -> {
            if (monsterUseCase.senses().tilesToPlayer() < safeTiles) {
                monsterUseCase.steps().fleeFromPlayer();
            } else {
                monsterUseCase.wander();
            }
        };
    }

    @Override
    public void think(MonsterUseCase monsterUseCase) {
        if (!monsterUseCase.carriesLoot()) {
            hunter.think(monsterUseCase);
        } else {
            runaway.think(monsterUseCase);
        }
    }

    @Override
    public void hurt(MonsterUseCase monsterUseCase) {
        (monsterUseCase.carriesLoot() ? runaway : hunter).hurt(monsterUseCase);
    }
}
