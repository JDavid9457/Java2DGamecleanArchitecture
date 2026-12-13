package domain.usecase.input;

import domain.model.exceptions.BusinessException;
import domain.model.game.GameAction;
import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import domain.usecase.item.Item;
import domain.usecase.item.ItemCatalog;
import domain.usecase.item.Pickup;
import domain.usecase.text.GameText;
import domain.usecase.trade.TradeUseCase;

/** Trading with the merchant: choose Buy/Sell/Leave, then buy or sell items. */
public class TradeInput extends StateInput {

    // Pages of the trade screen (ui.subState)
    public static final int SELECT = 0;
    public static final int BUY = 1;
    public static final int SELL = 2;

    // Options of the SELECT page (ui.selectedOption)
    public static final int BUY_OPTION = 0;
    public static final int SELL_OPTION = 1;
    public static final int LEAVE_OPTION = 2;

    private final TradeUseCase trade;
    private final ItemCatalog catalog;

    public TradeInput(GameContext game) {
        super(game);
        this.trade = new TradeUseCase(game.tradeRules);
        this.catalog = new ItemCatalog(game);
    }

    @Override
    public void handle(GameAction action) {
        switch (game.ui.subState) {
            case SELECT:
                moveMenuCursor(action, LEAVE_OPTION, true);
                if (action == GameAction.CONFIRM) {
                    confirmSelect();
                }
                break;
            case BUY:
                moveNpcSlot(action);
                if (action == GameAction.CONFIRM) {
                    buySelectedItem();
                }
                backOnEscape(action);
                break;
            case SELL:
                movePlayerSlot(action);
                if (action == GameAction.CONFIRM) {
                    sellSelectedItem();
                }
                backOnEscape(action);
                break;
        }
    }

    private void confirmSelect() {
        switch (game.ui.selectedOption) {
            case BUY_OPTION:
                game.ui.subState = BUY;
                break;
            case SELL_OPTION:
                game.ui.subState = SELL;
                break;
            case LEAVE_OPTION:
                game.ui.selectedOption = 0;
                showDialogue(GameText.COME_AGAIN);
                break;
        }
    }

    private void buySelectedItem() {
        Entity merchant = game.ui.merchant;
        Player player = game.player();
        int itemIndex = UiState.itemIndexOnSlot(game.ui.merchantSlotCol, game.ui.merchantSlotRow);
        if (!merchant.inventory().hasItemAt(itemIndex)) {
            return; // Empty slot
        }
        try {
            Item item = merchant.inventory().get(itemIndex);
            if (item instanceof Pickup supplies) {
                trade.buyAndUse(player.wallet(), supplies, player);
            } else {
                // A new one of its kind: the merchant keeps showing the one on sale
                trade.buy(player.wallet(), player.inventory(), catalog.create(item.id()));
            }
        } catch (BusinessException e) {
            rejectTrade(e.getMessage());
        }
    }

    private void sellSelectedItem() {
        Player player = game.player();
        int itemIndex = UiState.itemIndexOnSlot(game.ui.playerSlotCol, game.ui.playerSlotRow);
        if (!player.inventory().hasItemAt(itemIndex)) {
            return; // Empty slot
        }
        try {
            boolean equipped = player.isEquipped(player.inventory().get(itemIndex));
            trade.sell(player.wallet(), player.inventory(), itemIndex, equipped);
        } catch (BusinessException e) {
            game.ui.selectedOption = 0;
            rejectTrade(e.getMessage());
        }
    }

    // Back to the Buy/Sell/Leave page and explain why with a dialogue
    private void rejectTrade(String reason) {
        game.ui.subState = SELECT;
        showDialogue(reason);
    }

    private void showDialogue(String text) {
        game.events.showDialogue(text);
    }

    private void backOnEscape(GameAction action) {
        if (action == GameAction.MENU) {
            game.ui.subState = SELECT;
        }
    }
}
