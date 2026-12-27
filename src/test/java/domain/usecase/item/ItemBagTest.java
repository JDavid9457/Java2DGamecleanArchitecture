package domain.usecase.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.exceptions.BusinessException;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Merchant;
import domain.usecase.entity.Player;
import domain.usecase.rules.StandardTradeRules;
import domain.usecase.trade.TradeUseCase;

/** Alike potions share one slot with a count; using, selling or buying changes the count. */
class ItemBagTest {

    private final GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final Player player = game.player();

    private Item lastSlot() {
        return player.inventory().get(player.inventory().size() - 1);
    }

    @Test
    void twoAlikePotionsShareOneSlot() {
        int slots = player.inventory().size();

        new RedPotion(game.events()).pickUp(player);
        new RedPotion(game.events()).pickUp(player);

        assertEquals(slots + 1, player.inventory().size());
        assertEquals(2, lastSlot().amount());
    }

    @Test
    void differentPotionsTakeTheirOwnSlots() {
        int slots = player.inventory().size();

        new RedPotion(game.events()).pickUp(player);
        new BluePotion(game.events()).pickUp(player);

        assertEquals(slots + 2, player.inventory().size());
    }

    @Test
    void alikeWeaponsShareOneSlotToo() {
        int slots = player.inventory().size();

        new Axe(game.events()).pickUp(player);
        new Axe(game.events()).pickUp(player);

        assertEquals(slots + 1, player.inventory().size());
        assertEquals(2, lastSlot().amount());
    }

    @Test
    void theSpareOnesOfTheWeaponInHandCanBeSoldButNotTheLast() {
        TradeUseCase trade = new TradeUseCase(new StandardTradeRules());
        new NormalSword(game.events()).pickUp(player);
        Item swords = player.equipment().weapon();
        int index = player.inventory().items().indexOf(swords);
        assertEquals(2, swords.amount());

        trade.sell(player.wallet(), player.inventory(), index, true);

        assertEquals(1, swords.amount());
        assertThrows(BusinessException.class, () -> trade.sell(player.wallet(), player.inventory(), index, true));
    }

    @Test
    void drinkingOneLeavesTheRestAndTheLastEmptiesTheSlot() {
        player.life().drain(10);
        int slots = player.inventory().size();
        new RedPotion(game.events()).pickUp(player);
        new RedPotion(game.events()).pickUp(player);
        Item stack = lastSlot();

        stack.useFromInventory(player);
        int afterOne = stack.amount();
        player.life().drain(1);
        stack.useFromInventory(player);

        assertEquals(1, afterOne);
        assertEquals(slots, player.inventory().size());
    }

    @Test
    void aFullInventoryStillTakesOneMoreOfAStack() {
        new RedPotion(game.events()).pickUp(player);
        while (!player.inventory().isFull()) {
            player.inventory().add(new Axe(game.events()));
        }

        assertTrue(ItemBag.hasRoomFor(player.inventory(), new RedPotion(game.events())));
        assertFalse(ItemBag.hasRoomFor(player.inventory(), new BluePotion(game.events())));
    }

    @Test
    void sellingFromAStackSellsOne() {
        new RedPotion(game.events()).pickUp(player);
        new RedPotion(game.events()).pickUp(player);
        Item stack = lastSlot();
        int index = player.inventory().size() - 1;

        new TradeUseCase(new StandardTradeRules()).sell(player.wallet(), player.inventory(), index, false);

        assertEquals(1, stack.amount());
    }

    @Test
    void buyingTwiceGivesTwoOfTheirOwnAndTheMerchantKeepsHis() {
        Merchant merchant = new Merchant(game);
        Item onSale = merchant.inventory().get(0);
        TradeUseCase trade = new TradeUseCase(new StandardTradeRules());
        ItemCatalog catalog = new ItemCatalog(game.events());
        player.setCoins(500);

        trade.buy(player.wallet(), player.inventory(), catalog.create(onSale.id()));
        trade.buy(player.wallet(), player.inventory(), catalog.create(onSale.id()));

        assertEquals(2, lastSlot().amount());
        assertNotSame(onSale, lastSlot());
        assertEquals(1, onSale.amount());
    }
}
