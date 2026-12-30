package domain.usecase.trade;

import java.util.Objects;

import domain.usecase.item.gateway.ItemUser;
import domain.model.character.Inventory;
import domain.model.character.Pouch;
import domain.model.character.Wallet;
import domain.model.exceptions.BusinessErrorMessage;
import domain.model.exceptions.BusinessException;
import domain.model.game.Ammo;
import domain.model.rules.gateway.TradeRules;
import domain.model.trade.PurchaseResult;
import domain.model.trade.SaleResult;
import domain.usecase.item.ItemBagUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.PickupUseCase;

/**
 * Buying from and selling to a merchant. Checks the trade rules first, so
 * a refused trade changes nothing; a refusal is a {@link BusinessException}
 * for the caller to show to the player.
 */
public class TradeUseCase {

    private final TradeRules rules;

    /**
     * @param rules prices and conditions of a trade, not null
     * @throws NullPointerException if rules is null
     */
    public TradeUseCase(TradeRules rules) {
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    /**
     * The buyer pays the item's price and the item goes to the buyer's inventory.
     *
     * @param wallet      the buyer's coins, not null
     * @param inventory   the buyer's inventory, not null
     * @param itemUseCase what the merchant sells, not null
     * @throws NullPointerException if an argument is null
     * @throws BusinessException    NOT_ENOUGH_COINS or INVENTORY_FULL; nothing changes then
     */
    public void buy(Wallet wallet, Inventory<ItemUseCase> inventory, ItemUseCase itemUseCase) {
        Objects.requireNonNull(itemUseCase, "item");
        int room = ItemBagUseCase.hasRoomFor(inventory, itemUseCase) ? Math.max(1, inventory.freeSlots()) : 0;
        PurchaseResult result = rules.checkPurchase(itemUseCase.price(), wallet.coins(), room);
        if (result == PurchaseResult.NOT_ENOUGH_COINS) {
            throw new BusinessException(BusinessErrorMessage.NOT_ENOUGH_COINS);
        }
        if (result == PurchaseResult.INVENTORY_FULL) {
            throw new BusinessException(BusinessErrorMessage.INVENTORY_FULL);
        }
        wallet.spend(itemUseCase.price());
        ItemBagUseCase.store(inventory, itemUseCase);
    }

    /**
     * The buyer pays and gets what is bought at once (bottles, bullets): it
     * does not take a slot in the inventory.
     *
     * @param wallet   the buyer's coins, not null
     * @param supplies what the merchant sells, not null
     * @param buyer    who gets it, not null
     * @throws NullPointerException if an argument is null
     * @throws BusinessException    NOT_ENOUGH_COINS; nothing changes then
     */
    public void buyAndUse(Wallet wallet, PickupUseCase supplies, ItemUser buyer) {
        Objects.requireNonNull(buyer, "buyer");
        if (rules.checkPurchase(supplies.price(), wallet.coins(), 1) == PurchaseResult.NOT_ENOUGH_COINS) {
            throw new BusinessException(BusinessErrorMessage.NOT_ENOUGH_COINS);
        }
        wallet.spend(supplies.price());
        supplies.pickUp(buyer);
    }

    /**
     * Sells one of the things carried in the pouch (an empty bottle), for half its price.
     *
     * @param wallet the seller's money, not null
     * @param pouch  what they carry, not null
     * @param kind   what is sold, not null
     * @param price  what one costs new, &gt;= 0
     * @return what was paid, &gt;= 0
     * @throws BusinessException NOTHING_TO_SELL if there are none left
     */
    public int sellSupplies(Wallet wallet, Pouch pouch, Ammo kind, int price) {
        Objects.requireNonNull(wallet, "wallet");
        if (pouch.count(kind) == 0) {
            throw new BusinessException(BusinessErrorMessage.NOTHING_TO_SELL);
        }
        pouch.use(kind, 1);
        int paid = rules.sellPrice(price);
        wallet.earn(paid);
        return paid;
    }

    /**
     * One of the item leaves the seller's inventory and the seller gets the sell price.
     *
     * @param wallet    the seller's coins, not null
     * @param inventory the seller's inventory, not null
     * @param itemIndex position of the item in the inventory; must hold an item
     * @param equipped  true if that item is in the seller's hands
     * @throws NullPointerException      if wallet or inventory is null
     * @throws IndexOutOfBoundsException if there is no item at itemIndex
     * @throws BusinessException         ITEM_EQUIPPED; nothing changes then
     */
    public void sell(Wallet wallet, Inventory<ItemUseCase> inventory, int itemIndex, boolean equipped) {
        Objects.requireNonNull(wallet, "wallet");
        ItemUseCase itemUseCase = inventory.get(itemIndex);
        // Of several alike, only the last one is in use: the spare ones can be sold
        boolean inUse = equipped && itemUseCase.amount() == 1;
        if (rules.checkSale(inUse) == SaleResult.ITEM_EQUIPPED) {
            throw new BusinessException(BusinessErrorMessage.ITEM_EQUIPPED);
        }
        ItemBagUseCase.takeOne(inventory, itemUseCase);
        wallet.earn(rules.sellPrice(itemUseCase.price()));
    }
}
