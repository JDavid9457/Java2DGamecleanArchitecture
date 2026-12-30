package domain.usecase.monster;

import java.util.Objects;
import java.util.Optional;

import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.Entity;

/** Walks to a place and guards it: it shoots the enemies it has in line, but never goes after them. */
public class PostBrain extends AllyBrain {

    private static final double SIGHT_TILES = 7;

    private final GridPoint post;

    /** @param post tile it guards, not null */
    public PostBrain(GridPoint post) {
        this.post = Objects.requireNonNull(post, "post");
    }

    @Override
    public void think(Monster monster) {
        Optional<Entity> enemy = monster.isArmed()
                ? monster.senses().nearestEnemyOfThePlayer(SIGHT_TILES) : Optional.empty();
        if (enemy.isEmpty() || !shootIfInLine(monster, enemy.get())) {
            monster.steps().walkTo(post);
        }
    }
}
