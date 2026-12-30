package domain.usecase.monster;

import java.util.Objects;
import java.util.Optional;

import domain.usecase.monster.gateway.MonsterBrain;
import domain.usecase.entity.EntityUseCase;

/** Runs at the nearest enemy and goes off when it gets to it. With nobody near, it waits where it is. */
public class BomberBrainUseCase implements MonsterBrain {

    /** How far it looks for somebody to run at. */
    public static final double SIGHT_TILES = 20;
    private static final double TOUCH_TILES = 1.3;

    private final Runnable goOff;

    /** @param goOff what happens when it gets to an enemy, not null */
    public BomberBrainUseCase(Runnable goOff) {
        this.goOff = Objects.requireNonNull(goOff, "goOff");
    }

    @Override
    public void think(MonsterUseCase monsterUseCase) {
        Optional<EntityUseCase> enemy = monsterUseCase.senses().nearestEnemyOfThePlayer(SIGHT_TILES);
        if (enemy.isEmpty()) {
            monsterUseCase.holdStill();
        } else if (monsterUseCase.senses().tilesTo(enemy.get()) <= TOUCH_TILES) {
            goOff.run();
        } else {
            monsterUseCase.steps().chase(enemy.get());
        }
    }
}
