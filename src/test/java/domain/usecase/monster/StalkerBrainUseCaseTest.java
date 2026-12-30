package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;
import org.junit.jupiter.api.Test;

/** At the edge of the light it walks round the player, then rushes in to bite. */
class StalkerBrainUseCaseTest {

    private static final int TILE = 48;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final StalkerBrainUseCase brain = new StalkerBrainUseCase(4, 20, new Random(1),
            new WanderBrainUseCase(new Random(1), 1000));

    private ZombieUseCase zombieTilesRightOfThePlayer(int tiles) {
        ZombieUseCase zombieUseCase = new ZombieUseCase(game);
        zombieUseCase.moveTo(playerUseCase.worldX() + tiles * TILE, playerUseCase.worldY());
        return zombieUseCase;
    }

    @Test
    void atTheEdgeOfTheLightItWalksRoundThePlayer() {
        ZombieUseCase zombieUseCase = zombieTilesRightOfThePlayer(4);

        brain.think(zombieUseCase);

        assertTrue(zombieUseCase.direction() == Direction.UP || zombieUseCase.direction() == Direction.DOWN);
        assertFalse(brain.isRushing());
    }

    @Test
    void tooCloseItBacksAway() {
        ZombieUseCase zombieUseCase = zombieTilesRightOfThePlayer(2);

        brain.think(zombieUseCase);

        assertEquals(Direction.RIGHT, zombieUseCase.direction());
    }

    @Test
    void afterAWhileItRushesIn() {
        ZombieUseCase zombieUseCase = zombieTilesRightOfThePlayer(4);

        boolean rushed = false;
        for (int frame = 0; frame < 6 * 60 && !rushed; frame++) {
            brain.think(zombieUseCase);
            rushed = brain.isRushing();
        }

        assertTrue(rushed);
    }

    @Test
    void hurtItRushesInAtOnce() {
        ZombieUseCase zombieUseCase = zombieTilesRightOfThePlayer(4);

        brain.hurt(zombieUseCase);

        assertTrue(brain.isRushing());
    }
}
