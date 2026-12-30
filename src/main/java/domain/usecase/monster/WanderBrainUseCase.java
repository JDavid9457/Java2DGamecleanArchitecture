package domain.usecase.monster;

import java.util.Objects;
import java.util.random.RandomGenerator;

import domain.usecase.monster.gateway.MonsterBrain;

/**
 * The simplest brain: walks in a random direction, changing it every two
 * seconds, and now and then throws its projectile wherever it faces. When
 * hurt, it runs off the way the hit pushed it.
 */
public class WanderBrainUseCase implements MonsterBrain {

    private final RandomGenerator random;
    private final int throwOneIn;

    /**
     * @param random     where the chance of throwing comes from, not null
     * @param throwOneIn each frame there is one chance in this many of throwing, &gt;= 1
     * @throws NullPointerException     if random is null
     * @throws IllegalArgumentException if throwOneIn is less than 1
     */
    public WanderBrainUseCase(RandomGenerator random, int throwOneIn) {
        if (throwOneIn < 1) {
            throw new IllegalArgumentException("throwOneIn must be >= 1 but was " + throwOneIn);
        }
        this.random = Objects.requireNonNull(random, "random");
        this.throwOneIn = throwOneIn;
    }

    @Override
    public void think(MonsterUseCase monsterUseCase) {
        monsterUseCase.wander();
        if (random.nextInt(throwOneIn) == 0) {
            monsterUseCase.shoot();
        }
    }

    @Override
    public void hurt(MonsterUseCase monsterUseCase) {
        monsterUseCase.runWithThePush();
    }
}
