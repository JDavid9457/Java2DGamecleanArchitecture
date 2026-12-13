package domain.usecase.monster;

import java.util.Objects;

/**
 * Hunts the player: while they are far it behaves like its idle brain; when
 * they come close (or hurt it) it chases them along the shortest path, and it
 * gives up when they get far enough away.
 */
public class HunterBrain implements MonsterBrain {

    private final HunterSenses senses;
    private final MonsterBrain idle;
    private boolean chasing;

    /**
     * @param senses how far it notices the player and when it gives up, not null
     * @param idle   what it does while not chasing, not null
     * @throws NullPointerException if an argument is null
     */
    public HunterBrain(HunterSenses senses, MonsterBrain idle) {
        this.senses = Objects.requireNonNull(senses, "senses");
        this.idle = Objects.requireNonNull(idle, "idle");
    }

    @Override
    public void think(Monster monster) {
        double distance = monster.tilesToPlayer();
        if (distance <= senses.sightTiles()) {
            chasing = true;
        } else if (distance > senses.giveUpTiles()) {
            chasing = false;
        }

        if (chasing) {
            monster.chasePlayer();
        } else {
            idle.think(monster);
        }
    }

    // Whoever hurts it is found at once, even from afar
    @Override
    public void hurt(Monster monster) {
        chasing = true;
    }

    /** @return true while it is after the player */
    public boolean isChasing() {
        return chasing;
    }
}
