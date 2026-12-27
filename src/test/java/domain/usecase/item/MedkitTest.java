package domain.usecase.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import org.junit.jupiter.api.Test;

/** A medkit heals a hurt player at once, and is kept, stacked, when life is full. */
class MedkitTest {

    private final GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final Player player = game.player();

    @Test
    void aHurtPlayerIsHealedAtOnceAndKeepsNothing() {
        player.life().drain(6);
        int life = player.life().current();
        int slots = player.inventory().size();

        assertTrue(new Medkit(game.events()).pickUp(player));

        assertEquals(life + 4, player.life().current());
        assertEquals(slots, player.inventory().size());
    }

    @Test
    void withFullLifeMedkitsAreKeptInOneSlot() {
        int slots = player.inventory().size();

        new Medkit(game.events()).pickUp(player);
        new Medkit(game.events()).pickUp(player);
        new Medkit(game.events()).pickUp(player);

        assertEquals(slots + 1, player.inventory().size());
        assertEquals(3, player.inventory().get(slots).amount());
    }

    @Test
    void aKeptMedkitHealsLaterAndIsNotWastedAtFullLife() {
        new Medkit(game.events()).pickUp(player);
        new Medkit(game.events()).pickUp(player);
        Item stack = player.inventory().get(player.inventory().size() - 1);

        stack.useFromInventory(player);
        int keptAtFullLife = stack.amount();
        player.life().drain(4);
        stack.useFromInventory(player);

        assertEquals(2, keptAtFullLife);
        assertEquals(1, stack.amount());
        assertEquals(player.life().max(), player.life().current());
    }
}
