package domain.usecase.trade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.MerchantUseCase;
import domain.usecase.input.MenuDeskUseCase;
import domain.usecase.input.TradeInputUseCase;
import domain.usecase.item.ItemUseCase;

/** The empty bottles are on the page to sell, after what is in the bag, and only if there are any. */
class BottlesForSaleTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));

    @BeforeEach
    void selling() {
        game.openTradeWith(new MerchantUseCase(game));
        game.ui().subState = TradeInputUseCase.SELL;
        int index = game.player().inventory().size();
        game.ui().playerSlotCol = index % 5;
        game.ui().playerSlotRow = index / 5;
    }

    private void pressEnter() {
        new TradeInputUseCase(new MenuDeskUseCase(game.ui(), game.audio()), game).handle(GameAction.CONFIRM);
    }

    @Test
    void theyAreSoldOneByOneUntilNoneIsLeft() {
        game.player().pouch().add(Ammo.BOTTLE, 2);
        int coins = game.player().wallet().coins();
        ItemUseCase last = game.player().belongings().forSale().getLast();
        assertEquals(ItemId.EMPTY_BOTTLE, last.id());
        assertEquals(2, last.amount());

        pressEnter();
        assertEquals(1, game.player().pouch().count(Ammo.BOTTLE));
        assertTrue(game.player().wallet().coins() > coins);

        pressEnter();
        pressEnter();
        assertEquals(0, game.player().pouch().count(Ammo.BOTTLE));
        assertEquals(game.player().inventory().items(), game.player().belongings().forSale());
        assertEquals(TradeInputUseCase.SELL, game.ui().subState);
    }
}
