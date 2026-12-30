package domain.usecase.rules;

import static domain.model.validation.Preconditions.requireNonNegative;

import domain.model.rules.gateway.TradeRules;
import domain.model.trade.PurchaseResult;
import domain.model.trade.SaleResult;

/** The merchant buys items back at half their price and never takes equipped items. */
public class StandardTradeRulesUseCase implements TradeRules {

    private static final int SELL_PRICE_DIVISOR = 2;

    @Override
    public PurchaseResult checkPurchase(int price, int coins, int freeSlots) {
        requireNonNegative(price, "price");
        requireNonNegative(coins, "coins");
        requireNonNegative(freeSlots, "freeSlots");

        if (price > coins) {
            return PurchaseResult.NOT_ENOUGH_COINS;
        }
        if (freeSlots == 0) {
            return PurchaseResult.INVENTORY_FULL;
        }
        return PurchaseResult.APPROVED;
    }

    @Override
    public SaleResult checkSale(boolean equipped) {
        return equipped ? SaleResult.ITEM_EQUIPPED : SaleResult.APPROVED;
    }

    @Override
    public int sellPrice(int price) {
        return requireNonNegative(price, "price") / SELL_PRICE_DIVISOR;
    }
}
