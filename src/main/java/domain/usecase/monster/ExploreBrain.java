package domain.usecase.monster;

import java.util.Objects;

import domain.model.exploration.ExploredMap;
import domain.usecase.world.World;

/**
 * Goes on its own through every part of the map nobody has seen, drawing it.
 * It shoots the enemies it has in line, but does not go after them. It stops
 * when there is nothing left to see, or when it is badly damaged.
 */
public class ExploreBrain extends AllyBrain {

    /** How far it sees, in tiles. */
    public static final int SIGHT_TILES = 6;
    private static final int BADLY_DAMAGED = 30;

    private final Runnable finished;
    private final Runnable tired;
    private final LongWalk walk = new LongWalk();

    /**
     * @param finished what happens when it has seen everything it can get to, not null
     * @param tired    what happens when it is badly damaged, not null
     */
    public ExploreBrain(Runnable finished, Runnable tired) {
        this.finished = Objects.requireNonNull(finished, "finished");
        this.tired = Objects.requireNonNull(tired, "tired");
    }

    @Override
    public void think(Monster monster) {
        World world = monster.surroundings().world();
        ExploredMap explored = monster.surroundings().explored();
        int map = world.currentMap();
        explored.reveal(map, monster.senses().ownTile(), SIGHT_TILES);
        if (monster.lifeAtOrBelow(BADLY_DAMAGED)) {
            tired.run();
            return;
        }
        boolean shooting = monster.senses().nearestEnemyOfThePlayer(SIGHT_TILES)
                .filter(enemy -> shootIfInLine(monster, enemy)).isPresent();
        if (!shooting && !walk.advance(monster, place -> !explored.isExplored(map, place.col(), place.row()))) {
            finished.run();
        }
    }
}
