package domain.usecase.monster;

import java.util.Objects;
import java.util.Optional;

import domain.contracts.MonsterBrain;
import domain.usecase.entity.Entity;

/** Runs at the nearest enemy and goes off when it gets to it. With nobody near, it waits where it is. */
public class BomberBrain implements MonsterBrain {

    /** How far it looks for somebody to run at. */
    public static final double SIGHT_TILES = 20;
    private static final double TOUCH_TILES = 1.3;

    private final Runnable goOff;

    /** @param goOff what happens when it gets to an enemy, not null */
    public BomberBrain(Runnable goOff) {
        this.goOff = Objects.requireNonNull(goOff, "goOff");
    }

    @Override
    public void think(Monster monster) {
        Optional<Entity> enemy = monster.senses().nearestEnemyOfThePlayer(SIGHT_TILES);
        if (enemy.isEmpty()) {
            monster.holdStill();
        } else if (monster.senses().tilesTo(enemy.get()) <= TOUCH_TILES) {
            goOff.run();
        } else {
            monster.steps().chase(enemy.get());
        }
    }
}
