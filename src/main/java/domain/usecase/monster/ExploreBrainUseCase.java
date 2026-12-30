package domain.usecase.monster;

import java.util.Objects;

import domain.model.exploration.ExploredMap;
import domain.usecase.world.WorldUseCase;

/**
 * Goes on its own through every part of the map nobody has seen, drawing it.
 * It shoots the enemies it has in line, but does not go after them. It stops
 * when there is nothing left to see, or when it is badly damaged.
 */
public class ExploreBrainUseCase extends AllyBrainUseCase {

    /** How far it sees, in tiles. */
    public static final int SIGHT_TILES = 6;
    private static final int BADLY_DAMAGED = 30;

    private final Runnable finished;
    private final Runnable tired;
    private final LongWalkUseCase walk = new LongWalkUseCase();

    /**
     * @param finished what happens when it has seen everything it can get to, not null
     * @param tired    what happens when it is badly damaged, not null
     */
    public ExploreBrainUseCase(Runnable finished, Runnable tired) {
        this.finished = Objects.requireNonNull(finished, "finished");
        this.tired = Objects.requireNonNull(tired, "tired");
    }

    @Override
    public void think(MonsterUseCase monsterUseCase) {
        WorldUseCase worldUseCase = monsterUseCase.surroundings().world();
        ExploredMap explored = monsterUseCase.surroundings().explored();
        int map = worldUseCase.currentMap();
        explored.reveal(map, monsterUseCase.senses().ownTile(), SIGHT_TILES);
        if (monsterUseCase.lifeAtOrBelow(BADLY_DAMAGED)) {
            tired.run();
            return;
        }
        boolean shooting = monsterUseCase.senses().nearestEnemyOfThePlayer(SIGHT_TILES)
                .filter(enemy -> shootIfInLine(monsterUseCase, enemy)).isPresent();
        if (!shooting && !walk.advance(monsterUseCase, place -> !explored.isExplored(map, place.col(), place.row()))) {
            finished.run();
        }
    }
}
