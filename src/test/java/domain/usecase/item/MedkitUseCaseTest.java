package domain.usecase.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;
import org.junit.jupiter.api.Test;

/** A medkit heals a hurt player at once, and is kept, stacked, when life is full. */
class MedkitUseCaseTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();

    @Test
    void aHurtPlayerIsHealedAtOnceAndKeepsNothing() {
        playerUseCase.life().drain(6);
        int slots = playerUseCase.inventory().size();

        assertTrue(new MedkitUseCase(game.events()).pickUp(playerUseCase));

        assertEquals(playerUseCase.life().max(), playerUseCase.life().current());
        assertEquals(slots, playerUseCase.inventory().size());
    }

    @Test
    void withFullLifeMedkitsAreKeptInOneSlot() {
        int slots = playerUseCase.inventory().size();

        new MedkitUseCase(game.events()).pickUp(playerUseCase);
        new MedkitUseCase(game.events()).pickUp(playerUseCase);
        new MedkitUseCase(game.events()).pickUp(playerUseCase);

        assertEquals(slots + 1, playerUseCase.inventory().size());
        assertEquals(3, playerUseCase.inventory().get(slots).amount());
    }

    @Test
    void aKeptMedkitHealsLaterAndIsNotWastedAtFullLife() {
        new MedkitUseCase(game.events()).pickUp(playerUseCase);
        new MedkitUseCase(game.events()).pickUp(playerUseCase);
        ItemUseCase stack = playerUseCase.inventory().get(playerUseCase.inventory().size() - 1);

        stack.useFromInventory(playerUseCase);
        int keptAtFullLife = stack.amount();
        playerUseCase.life().drain(4);
        stack.useFromInventory(playerUseCase);

        assertEquals(2, keptAtFullLife);
        assertEquals(1, stack.amount());
        assertEquals(playerUseCase.life().max(), playerUseCase.life().current());
    }
}
