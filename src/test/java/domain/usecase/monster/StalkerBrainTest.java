package domain.usecase.monster;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import org.junit.jupiter.api.Test;

/** At the edge of the light it walks round the player, then rushes in to bite. */
class StalkerBrainTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();
    private final StalkerBrain brain = new StalkerBrain(4, 20, new Random(1), new WanderBrain(new Random(1), 1000));

    private Zombie zombieTilesRightOfThePlayer(int tiles) {
        Zombie zombie = new Zombie(game);
        zombie.worldX = player.worldX + tiles * TILE;
        zombie.worldY = player.worldY;
        return zombie;
    }

    @Test
    void atTheEdgeOfTheLightItWalksRoundThePlayer() {
        Zombie zombie = zombieTilesRightOfThePlayer(4);

        brain.think(zombie);

        assertTrue(zombie.direction == Direction.UP || zombie.direction == Direction.DOWN);
        assertFalse(brain.isRushing());
    }

    @Test
    void tooCloseItBacksAway() {
        Zombie zombie = zombieTilesRightOfThePlayer(2);

        brain.think(zombie);

        assertEquals(Direction.RIGHT, zombie.direction);
    }

    @Test
    void afterAWhileItRushesIn() {
        Zombie zombie = zombieTilesRightOfThePlayer(4);

        boolean rushed = false;
        for (int frame = 0; frame < 6 * 60 && !rushed; frame++) {
            brain.think(zombie);
            rushed = brain.isRushing();
        }

        assertTrue(rushed);
    }

    @Test
    void hurtItRushesInAtOnce() {
        Zombie zombie = zombieTilesRightOfThePlayer(4);

        brain.hurt(zombie);

        assertTrue(brain.isRushing());
    }
}
