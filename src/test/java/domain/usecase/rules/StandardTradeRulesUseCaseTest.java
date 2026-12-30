package domain.usecase.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.model.rules.gateway.TradeRules;
import domain.model.trade.PurchaseResult;
import domain.model.trade.SaleResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StandardTradeRulesUseCaseTest {

    private final TradeRules rules = new StandardTradeRulesUseCase();

    @ParameterizedTest(name = "price {0}, coins {1}, free slots {2} -> {3}")
    @CsvSource({
            "25, 100, 5, APPROVED",
            "25, 25, 1, APPROVED",
            "26, 25, 5, NOT_ENOUGH_COINS",
            "25, 100, 0, INVENTORY_FULL",
            // Coins are checked before inventory space
            "26, 25, 0, NOT_ENOUGH_COINS",
    })
    void checkPurchase(int price, int coins, int freeSlots, PurchaseResult expected) {
        assertEquals(expected, rules.checkPurchase(price, coins, freeSlots));
    }

    @Test
    void checkPurchaseRejectsNegativeValues() {
        assertThrows(IllegalArgumentException.class, () -> rules.checkPurchase(-1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> rules.checkPurchase(0, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> rules.checkPurchase(0, 0, -1));
    }

    @Test
    void equippedItemsCannotBeSold() {
        assertEquals(SaleResult.ITEM_EQUIPPED, rules.checkSale(true));
        assertEquals(SaleResult.APPROVED, rules.checkSale(false));
    }

    @ParameterizedTest(name = "price {0} -> sells for {1}")
    @CsvSource({ "100, 50", "25, 12", "1, 0", "0, 0" })
    void merchantPaysHalfThePrice(int price, int expected) {
        assertEquals(expected, rules.sellPrice(price));
    }

    @Test
    void sellPriceRejectsNegativePrice() {
        assertThrows(IllegalArgumentException.class, () -> rules.sellPrice(-1));
    }
}
