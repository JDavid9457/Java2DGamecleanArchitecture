package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import domain.contracts.MonsterBrain;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;

class WanderBrainTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));

    // Always rolls the same number
    private static Random rolling(int value) {
        return new Random() {
            @Override
            public int nextInt(int bound) {
                return value;
            }
        };
    }

    private GreenSlime slimeWith(MonsterBrain brain) {
        GreenSlime slime = new GreenSlime(game);
        slime.useBrain(brain);
        slime.moveTo(game.player().worldX() + 3 * TILE, game.player().worldY());
        for (int frame = 0; frame < Monster.SHOT_COOLDOWN_FRAMES; frame++) {
            slime.update(); // the first shot becomes ready
        }
        return slime;
    }

    @Test
    void aLuckyRollThrowsTheProjectile() {
        GreenSlime slime = slimeWith(new WanderBrain(rolling(1), 100));
        slime.useBrain(new WanderBrain(rolling(0), 100));

        slime.setAction();

        assertTrue(slime.projectile().isAlive());
    }

    @Test
    void otherwiseItOnlyWanders() {
        GreenSlime slime = slimeWith(new WanderBrain(rolling(1), 100));

        slime.setAction();

        assertFalse(slime.projectile().isAlive());
    }

    @Test
    void whenHurtItRunsOffTheWayTheHitPushedIt() {
        GreenSlime slime = slimeWith(new WanderBrain(rolling(1), 100));
        game.player().face(Direction.RIGHT);

        slime.damageReaction();

        assertEquals(Direction.RIGHT, slime.direction());
    }

    @Test
    void aChanceBelowOneIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new WanderBrain(new Random(), 0));
    }
}
