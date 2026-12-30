package domain.usecase.monster;

import java.util.Objects;

import domain.contracts.MonsterBrain;

/**
 * A thief: it hunts the player like its hunter brain until it has stolen
 * something; then it does as its runaway brain says, keeping what it took. By
 * default it runs until it is far away, and then just wanders.
 */
public class ThiefBrain implements MonsterBrain {

    private final MonsterBrain hunter;
    private final MonsterBrain runaway;

    /**
     * @param hunter    what it does while it has stolen nothing, not null
     * @param safeTiles this far from the player it stops running, &gt; 0
     * @throws NullPointerException     if hunter is null
     * @throws IllegalArgumentException if safeTiles is not positive
     */
    public ThiefBrain(MonsterBrain hunter, double safeTiles) {
        this(hunter, untilFar(safeTiles));
    }

    /**
     * @param hunter  what it does while it has stolen nothing, not null
     * @param runaway what it does with what it stole, not null
     * @throws NullPointerException if one of them is null
     */
    public ThiefBrain(MonsterBrain hunter, MonsterBrain runaway) {
        this.hunter = Objects.requireNonNull(hunter, "hunter");
        this.runaway = Objects.requireNonNull(runaway, "runaway");
    }

    private static MonsterBrain untilFar(double safeTiles) {
        if (safeTiles <= 0) {
            throw new IllegalArgumentException("safeTiles must be > 0 but was " + safeTiles);
        }
        return monster -> {
            if (monster.senses().tilesToPlayer() < safeTiles) {
                monster.steps().fleeFromPlayer();
            } else {
                monster.wander();
            }
        };
    }

    @Override
    public void think(Monster monster) {
        if (!monster.carriesLoot()) {
            hunter.think(monster);
        } else {
            runaway.think(monster);
        }
    }

    @Override
    public void hurt(Monster monster) {
        (monster.carriesLoot() ? runaway : hunter).hurt(monster);
    }
}
