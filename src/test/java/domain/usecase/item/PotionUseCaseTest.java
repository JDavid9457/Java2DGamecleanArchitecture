package domain.usecase.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;
import org.junit.jupiter.api.Test;

class PotionUseCaseTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();

    private void drink(ItemUseCase potion) {
        playerUseCase.inventory().add(potion);
        playerUseCase.belongings().selectItem(playerUseCase.inventory().size() - 1);
    }

    @Test
    void theRedPotionHealsLifeAndIsUsedUp() {
        playerUseCase.life().drain(5);
        int before = playerUseCase.inventory().size();

        drink(new RedPotionUseCase(game.events()));

        assertEquals(playerUseCase.life().max(), playerUseCase.life().current());
        assertEquals(before, playerUseCase.inventory().size());
    }

    @Test
    void theBluePotionIsASpeedTonicAndIsUsedUp() {
        int before = playerUseCase.inventory().size();

        drink(new BluePotionUseCase(game.events()));

        assertTrue(playerUseCase.haste().isActive());
        assertEquals(before, playerUseCase.inventory().size());
    }
}
