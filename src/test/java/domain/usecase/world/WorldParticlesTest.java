package domain.usecase.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Entity;

/** What flies or burns can throw more things while it moves. */
class WorldParticlesTest {

    private final GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));

    @Test
    void aParticleCanThrowAnotherWhileItMoves() {
        Entity thrown = new Entity(game) {
        };
        Entity flame = new Entity(game) {
            @Override
            public void update() {
                game.world().particles.add(thrown);
            }
        };
        game.world().particles.clear();
        game.world().particles.add(flame);
        game.world().particles.add(new Entity(game) {
        });

        game.world().update();

        assertEquals(3, game.world().particles.size());
        assertTrue(game.world().particles.contains(thrown));
    }
}
