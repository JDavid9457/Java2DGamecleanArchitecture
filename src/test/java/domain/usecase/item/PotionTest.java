package domain.usecase.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import org.junit.jupiter.api.Test;

class PotionTest {

    private final GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final Player player = game.player();

    private void drink(Item potion) {
        player.inventory().add(potion);
        player.belongings().selectItem(player.inventory().size() - 1);
    }

    @Test
    void theRedPotionHealsLifeAndIsUsedUp() {
        player.life().drain(5);
        int before = player.inventory().size();

        drink(new RedPotion(game.events()));

        assertEquals(player.life().max(), player.life().current());
        assertEquals(before, player.inventory().size());
    }

    @Test
    void theBluePotionIsASpeedTonicAndIsUsedUp() {
        int before = player.inventory().size();

        drink(new BluePotion(game.events()));

        assertTrue(player.haste().isActive());
        assertEquals(before, player.inventory().size());
    }
}
