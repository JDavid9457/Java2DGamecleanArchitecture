package domain.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.BanknoteUseCase;
import domain.usecase.item.BronzeCoinUseCase;
import domain.usecase.item.CashBundleUseCase;
import domain.usecase.item.PickaxeUseCase;
import domain.usecase.rules.StandardTradeRulesUseCase;
import domain.usecase.trade.TradeUseCase;
import org.junit.jupiter.api.Test;

/** Money comes from coins, bills and wads, and from selling; buying takes it away. */
class MoneyTest {

    private static final int START_MONEY = 150;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final TradeUseCase trade = new TradeUseCase(new StandardTradeRulesUseCase());

    @Test
    void aNewGameStartsWithALittleMoney() {
        assertEquals(START_MONEY, playerUseCase.wallet().coins());
    }

    @Test
    void coinsBillsAndWadsAddTheirValue() {
        new BronzeCoinUseCase(game.events()).pickUp(playerUseCase);
        new BanknoteUseCase(game.events()).pickUp(playerUseCase);
        new CashBundleUseCase(game.events()).pickUp(playerUseCase);

        assertEquals(START_MONEY + 5 + 20 + 100, playerUseCase.wallet().coins());
    }

    @Test
    void buyingTakesThePriceAndSellingGivesHalfBack() {
        PickaxeUseCase pickaxeUseCase = new PickaxeUseCase(game.events());
        trade.buy(playerUseCase.wallet(), playerUseCase.inventory(), pickaxeUseCase);
        assertEquals(START_MONEY - pickaxeUseCase.price(), playerUseCase.wallet().coins());

        int slot = playerUseCase.inventory().items().indexOf(pickaxeUseCase);
        trade.sell(playerUseCase.wallet(), playerUseCase.inventory(), slot, false);
        assertEquals(START_MONEY - pickaxeUseCase.price() / 2, playerUseCase.wallet().coins());
    }

    @Test
    void cashIsNeverWorthNothing() {
        assertThrows(IllegalArgumentException.class, () -> new domain.usecase.item.CashUseCase(game.events(), 0,
                "objects/banknote") {
            @Override
            public domain.model.game.ItemId id() {
                return domain.model.game.ItemId.BANKNOTE;
            }
        });
    }
}
