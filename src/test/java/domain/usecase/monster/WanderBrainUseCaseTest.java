package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import domain.usecase.monster.gateway.MonsterBrain;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;

class WanderBrainUseCaseTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));

    // Always rolls the same number
    private static Random rolling(int value) {
        return new Random() {
            @Override
            public int nextInt(int bound) {
                return value;
            }
        };
    }

    private GreenSlimeUseCase slimeWith(MonsterBrain brain) {
        GreenSlimeUseCase slime = new GreenSlimeUseCase(game);
        slime.useBrain(brain);
        slime.moveTo(game.player().worldX() + 3 * TILE, game.player().worldY());
        for (int frame = 0; frame < MonsterUseCase.SHOT_COOLDOWN_FRAMES; frame++) {
            slime.update(); // the first shot becomes ready
        }
        return slime;
    }

    @Test
    void aLuckyRollThrowsTheProjectile() {
        GreenSlimeUseCase slime = slimeWith(new WanderBrainUseCase(rolling(1), 100));
        slime.useBrain(new WanderBrainUseCase(rolling(0), 100));

        slime.setAction();

        assertTrue(slime.projectile().isAlive());
    }

    @Test
    void otherwiseItOnlyWanders() {
        GreenSlimeUseCase slime = slimeWith(new WanderBrainUseCase(rolling(1), 100));

        slime.setAction();

        assertFalse(slime.projectile().isAlive());
    }

    @Test
    void whenHurtItRunsOffTheWayTheHitPushedIt() {
        GreenSlimeUseCase slime = slimeWith(new WanderBrainUseCase(rolling(1), 100));
        game.player().face(Direction.RIGHT);

        slime.damageReaction();

        assertEquals(Direction.RIGHT, slime.direction());
    }

    @Test
    void aChanceBelowOneIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new WanderBrainUseCase(new Random(), 0));
    }
}
