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
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.MerchantUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.rules.StandardTradeRulesUseCase;
import domain.usecase.trade.TradeUseCase;

/** Alike potions share one slot with a count; using, selling or buying changes the count. */
class ItemBagUseCaseTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();

    private ItemUseCase lastSlot() {
        return playerUseCase.inventory().get(playerUseCase.inventory().size() - 1);
    }

    @Test
    void twoAlikePotionsShareOneSlot() {
        int slots = playerUseCase.inventory().size();

        new RedPotionUseCase(game.events()).pickUp(playerUseCase);
        new RedPotionUseCase(game.events()).pickUp(playerUseCase);

        assertEquals(slots + 1, playerUseCase.inventory().size());
        assertEquals(2, lastSlot().amount());
    }

    @Test
    void differentPotionsTakeTheirOwnSlots() {
        int slots = playerUseCase.inventory().size();

        new RedPotionUseCase(game.events()).pickUp(playerUseCase);
        new BluePotionUseCase(game.events()).pickUp(playerUseCase);

        assertEquals(slots + 2, playerUseCase.inventory().size());
    }

    @Test
    void alikeWeaponsShareOneSlotToo() {
        int slots = playerUseCase.inventory().size();

        new AxeUseCase(game.events()).pickUp(playerUseCase);
        new AxeUseCase(game.events()).pickUp(playerUseCase);

        assertEquals(slots + 1, playerUseCase.inventory().size());
        assertEquals(2, lastSlot().amount());
    }

    @Test
    void theSpareOnesOfTheWeaponInHandCanBeSoldButNotTheLast() {
        TradeUseCase trade = new TradeUseCase(new StandardTradeRulesUseCase());
        new NormalSwordUseCase(game.events()).pickUp(playerUseCase);
        ItemUseCase swords = playerUseCase.equipment().weapon();
        int index = playerUseCase.inventory().items().indexOf(swords);
        assertEquals(2, swords.amount());

        trade.sell(playerUseCase.wallet(), playerUseCase.inventory(), index, true);

        assertEquals(1, swords.amount());
        assertThrows(BusinessException.class, () -> trade.sell(playerUseCase.wallet(), playerUseCase.inventory(),
                index, true));
    }

    @Test
    void drinkingOneLeavesTheRestAndTheLastEmptiesTheSlot() {
        playerUseCase.life().drain(10);
        int slots = playerUseCase.inventory().size();
        new RedPotionUseCase(game.events()).pickUp(playerUseCase);
        new RedPotionUseCase(game.events()).pickUp(playerUseCase);
        ItemUseCase stack = lastSlot();

        stack.useFromInventory(playerUseCase);
        int afterOne = stack.amount();
        playerUseCase.life().drain(1);
        stack.useFromInventory(playerUseCase);

        assertEquals(1, afterOne);
        assertEquals(slots, playerUseCase.inventory().size());
    }

    @Test
    void aFullInventoryStillTakesOneMoreOfAStack() {
        new RedPotionUseCase(game.events()).pickUp(playerUseCase);
        while (!playerUseCase.inventory().isFull()) {
            playerUseCase.inventory().add(new AxeUseCase(game.events()));
        }

        assertTrue(ItemBagUseCase.hasRoomFor(playerUseCase.inventory(), new RedPotionUseCase(game.events())));
        assertFalse(ItemBagUseCase.hasRoomFor(playerUseCase.inventory(), new BluePotionUseCase(game.events())));
    }

    @Test
    void sellingFromAStackSellsOne() {
        new RedPotionUseCase(game.events()).pickUp(playerUseCase);
        new RedPotionUseCase(game.events()).pickUp(playerUseCase);
        ItemUseCase stack = lastSlot();
        int index = playerUseCase.inventory().size() - 1;

        new TradeUseCase(new StandardTradeRulesUseCase()).sell(playerUseCase.wallet(), playerUseCase.inventory(),
                index, false);

        assertEquals(1, stack.amount());
    }

    @Test
    void buyingTwiceGivesTwoOfTheirOwnAndTheMerchantKeepsHis() {
        MerchantUseCase merchantUseCase = new MerchantUseCase(game);
        ItemUseCase onSale = merchantUseCase.inventory().get(0);
        TradeUseCase trade = new TradeUseCase(new StandardTradeRulesUseCase());
        ItemCatalogUseCase catalog = new ItemCatalogUseCase(game.events());
        playerUseCase.setCoins(500);

        trade.buy(playerUseCase.wallet(), playerUseCase.inventory(), catalog.create(onSale.id()));
        trade.buy(playerUseCase.wallet(), playerUseCase.inventory(), catalog.create(onSale.id()));

        assertEquals(2, lastSlot().amount());
        assertNotSame(onSale, lastSlot());
        assertEquals(1, onSale.amount());
    }
}
