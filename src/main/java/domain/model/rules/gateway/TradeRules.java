package domain.model.rules.gateway;

import domain.model.trade.PurchaseResult;
import domain.model.trade.SaleResult;

/** Contract for buying from and selling to a merchant. */
public interface TradeRules {

    /**
     * Decides whether the player can buy an item.
     * Coins are checked first, then inventory space.
     *
     * @param price      price of the item, &gt;= 0
     * @param coins      coins the player has, &gt;= 0
     * @param freeSlots  free places left in the player's inventory, &gt;= 0
     * @return APPROVED, NOT_ENOUGH_COINS or INVENTORY_FULL; never null
     * @throws IllegalArgumentException if a value is negative
     */
    PurchaseResult checkPurchase(int price, int coins, int freeSlots);

    /**
     * Decides whether the player can sell an item.
     *
     * @param equipped true if the item is the current weapon or shield
     * @return APPROVED or ITEM_EQUIPPED; never null
     */
    SaleResult checkSale(boolean equipped);

    /**
     * Coins the merchant pays for an item.
     *
     * @param price buy price of the item, &gt;= 0
     * @return the sell price, &gt;= 0 and &lt;= price
     * @throws IllegalArgumentException if price is negative
     */
    int sellPrice(int price);
}
