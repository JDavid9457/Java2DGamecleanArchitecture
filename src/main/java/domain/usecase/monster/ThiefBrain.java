package domain.usecase.monster;

import java.util.Objects;

/**
 * A thief: it hunts the player like its hunter brain until it has stolen
 * something; then it only runs, and once far away it just wanders, keeping
 * what it took.
 */
public class ThiefBrain implements MonsterBrain {

    private final MonsterBrain hunter;
    private final double safeTiles;

    /**
     * @param hunter    what it does while it has stolen nothing, not null
     * @param safeTiles this far from the player it stops running, &gt; 0
     * @throws NullPointerException     if hunter is null
     * @throws IllegalArgumentException if safeTiles is not positive
     */
    public ThiefBrain(MonsterBrain hunter, double safeTiles) {
        if (safeTiles <= 0) {
            throw new IllegalArgumentException("safeTiles must be > 0 but was " + safeTiles);
        }
        this.hunter = Objects.requireNonNull(hunter, "hunter");
        this.safeTiles = safeTiles;
    }

    @Override
    public void think(Monster monster) {
        if (!monster.carriesLoot()) {
            hunter.think(monster);
        } else if (monster.tilesToPlayer() < safeTiles) {
            monster.fleeFromPlayer();
        } else {
            monster.wander();
        }
    }

    @Override
    public void hurt(Monster monster) {
        hunter.hurt(monster);
    }
}
