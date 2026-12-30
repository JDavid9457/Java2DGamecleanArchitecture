package domain.usecase.monster;

import java.util.Objects;
import java.util.Optional;

import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.EntityUseCase;

/** Walks to a place and guards it: it shoots the enemies it has in line, but never goes after them. */
public class PostBrainUseCase extends AllyBrainUseCase {

    private static final double SIGHT_TILES = 7;

    private final GridPoint post;

    /** @param post tile it guards, not null */
    public PostBrainUseCase(GridPoint post) {
        this.post = Objects.requireNonNull(post, "post");
    }

    @Override
    public void think(MonsterUseCase monsterUseCase) {
        Optional<EntityUseCase> enemy = monsterUseCase.isArmed()
                ? monsterUseCase.senses().nearestEnemyOfThePlayer(SIGHT_TILES) : Optional.empty();
        if (enemy.isEmpty() || !shootIfInLine(monsterUseCase, enemy.get())) {
            monsterUseCase.steps().walkTo(post);
        }
    }
}
