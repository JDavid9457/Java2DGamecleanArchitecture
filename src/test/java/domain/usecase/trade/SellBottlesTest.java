package domain.usecase.trade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import domain.model.character.Pouch;
import domain.model.character.Wallet;
import domain.model.exceptions.BusinessException;
import domain.model.game.Ammo;
import domain.usecase.item.EmptyBottleUseCase;
import domain.usecase.rules.StandardTradeRulesUseCase;

/** Empty bottles are sold one by one, for half of what a new one costs. */
class SellBottlesTest {

    private final TradeUseCase trade = new TradeUseCase(new StandardTradeRulesUseCase());
    private final Wallet wallet = new Wallet(10);
    private final Pouch pouch = new Pouch();

    @Test
    void aBottleIsPaidAtHalfItsPrice() {
        pouch.add(Ammo.BOTTLE, 3);

        int paid = trade.sellSupplies(wallet, pouch, Ammo.BOTTLE, EmptyBottleUseCase.PRICE);

        assertEquals(EmptyBottleUseCase.PRICE, 2 * paid);
        assertEquals(10 + paid, wallet.coins());
        assertEquals(2, pouch.count(Ammo.BOTTLE));
    }

    @Test
    void withoutBottlesThereIsNothingToSell() {
        assertThrows(BusinessException.class,
                () -> trade.sellSupplies(wallet, pouch, Ammo.BOTTLE, EmptyBottleUseCase.PRICE));
        assertEquals(10, wallet.coins());
    }
}
