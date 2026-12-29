package domain.usecase.item;

import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import org.junit.jupiter.api.Test;

/** Buying the blue shield must be worth it: the player defends more with it. */
class ShieldDefenseTest {

    private final GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));

    @Test
    void theBlueShieldDefendsMoreThanTheWoodenOne() {
        int withWood = game.player().defense();

        game.player().equip(new BlueShield(game.events()));

        assertTrue(game.player().defense() > withWood);
    }
}
