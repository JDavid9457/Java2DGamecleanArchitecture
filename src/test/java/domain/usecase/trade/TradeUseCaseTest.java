package domain.usecase.trade;

import domain.model.gateways.GameEvents;
import domain.usecase.FakePorts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import domain.model.character.Inventory;
import domain.model.character.Wallet;
import domain.model.exceptions.BusinessErrorMessage;
import domain.model.exceptions.BusinessException;
import domain.usecase.item.Item;
import domain.usecase.item.Key;
import domain.usecase.item.NormalSword;
import domain.usecase.rules.StandardTradeRules;
import org.junit.jupiter.api.Test;

class TradeUseCaseTest {

    private static final GameEvents EVENTS = new FakePorts.Events();

    private final TradeUseCase trade = new TradeUseCase(new StandardTradeRules());
    private final Inventory<Item> inventory = new Inventory<>(2);
    private final Item key = new Key(EVENTS);

    @Test
    void buyingPaysThePriceAndTakesTheItem() {
        Wallet wallet = new Wallet(key.price() + 1);
        trade.buy(wallet, inventory, key);
        assertEquals(1, wallet.coins());
        assertEquals(List.of(key), inventory.items());
    }

    @Test
    void withoutEnoughCoinsNothingChanges() {
        Wallet wallet = new Wallet(key.price() - 1);
        BusinessException error = assertThrows(BusinessException.class, () -> trade.buy(wallet, inventory, key));
        assertEquals(BusinessErrorMessage.NOT_ENOUGH_COINS, error.error());
        assertEquals(key.price() - 1, wallet.coins());
        assertEquals(0, inventory.size());
    }

    @Test
    void withAFullInventoryNothingChanges() {
        inventory.add(new NormalSword(EVENTS));
        inventory.add(new NormalSword(EVENTS));
        Wallet wallet = new Wallet(key.price());
        BusinessException error = assertThrows(BusinessException.class, () -> trade.buy(wallet, inventory, key));
        assertEquals(BusinessErrorMessage.INVENTORY_FULL, error.error());
        assertEquals(key.price(), wallet.coins());
    }

    @Test
    void sellingGivesHalfThePrice() {
        Item sword = new NormalSword(EVENTS);
        inventory.add(sword);
        Wallet wallet = new Wallet(0);
        trade.sell(wallet, inventory, 0, false);
        assertEquals(sword.price() / 2, wallet.coins());
        assertEquals(0, inventory.size());
    }

    @Test
    void anEquippedItemCannotBeSold() {
        inventory.add(new NormalSword(EVENTS));
        Wallet wallet = new Wallet(0);
        BusinessException error = assertThrows(BusinessException.class, () -> trade.sell(wallet, inventory, 0, true));
        assertEquals(BusinessErrorMessage.ITEM_EQUIPPED, error.error());
        assertEquals(1, inventory.size());
        assertEquals(0, wallet.coins());
    }
}
