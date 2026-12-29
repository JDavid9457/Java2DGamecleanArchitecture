package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.entity.Player;
import domain.usecase.item.Banknote;
import domain.usecase.item.BronzeCoin;
import domain.usecase.item.CashBundle;
import domain.usecase.item.Pickaxe;
import domain.usecase.rules.StandardTradeRules;
import domain.usecase.trade.TradeUseCase;
import org.junit.jupiter.api.Test;

/** Money comes from coins, bills and wads, and from selling; buying takes it away. */
class MoneyTest {

    private static final int START_MONEY = 150;

    private final GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final Player player = game.player();
    private final TradeUseCase trade = new TradeUseCase(new StandardTradeRules());

    @Test
    void aNewGameStartsWithALittleMoney() {
        assertEquals(START_MONEY, player.wallet().coins());
    }

    @Test
    void coinsBillsAndWadsAddTheirValue() {
        new BronzeCoin(game.events()).pickUp(player);
        new Banknote(game.events()).pickUp(player);
        new CashBundle(game.events()).pickUp(player);

        assertEquals(START_MONEY + 5 + 20 + 100, player.wallet().coins());
    }

    @Test
    void buyingTakesThePriceAndSellingGivesHalfBack() {
        Pickaxe pickaxe = new Pickaxe(game.events());
        trade.buy(player.wallet(), player.inventory(), pickaxe);
        assertEquals(START_MONEY - pickaxe.price(), player.wallet().coins());

        int slot = player.inventory().items().indexOf(pickaxe);
        trade.sell(player.wallet(), player.inventory(), slot, false);
        assertEquals(START_MONEY - pickaxe.price() / 2, player.wallet().coins());
    }

    @Test
    void cashIsNeverWorthNothing() {
        assertThrows(IllegalArgumentException.class, () -> new domain.usecase.item.Cash(game.events(), 0, "objects/banknote") {
            @Override
            public domain.model.game.ItemId id() {
                return domain.model.game.ItemId.BANKNOTE;
            }
        });
    }
}
