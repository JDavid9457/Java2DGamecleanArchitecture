package domain.usecase.input;

import java.util.Objects;

import domain.model.exceptions.BusinessException;
import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.GameState;
import domain.model.game.SoundId;
import domain.model.gateways.GameEvents;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import domain.usecase.item.EmptyBottle;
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
    public static final int BOTTLES_OPTION = 2;
    public static final int LEAVE_OPTION = 3;

    private final Player player;
    private final GameEvents events;
    private final TradeUseCase trade;
    private final ItemCatalog catalog;

    public TradeInput(MenuDesk desk, Player player, TradeUseCase trade, GameEvents events) {
        super(desk);
        this.player = Objects.requireNonNull(player, "player");
        this.trade = Objects.requireNonNull(trade, "trade");
        this.events = Objects.requireNonNull(events, "events");
        this.catalog = new ItemCatalog(events);
    }

    @Override
    public void handle(GameAction action) {
        switch (ui.subState) {
            case SELECT:
                moveMenuCursor(action, LEAVE_OPTION, true);
                if (action == GameAction.CONFIRM) {
                    confirmSelect();
                } else if (action == GameAction.MENU) {
                    leave();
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
        switch (ui.selectedOption) {
            case BUY_OPTION:
                ui.subState = BUY;
                break;
            case SELL_OPTION:
                ui.subState = SELL;
                break;
            case BOTTLES_OPTION:
                sellBottle();
                break;
            case LEAVE_OPTION:
                leave();
                break;
        }
    }

    // The game goes on at once: the goodbye is seen over their head, and there is no box to close
    private void leave() {
        ui.selectedOption = 0;
        ui.merchant.speech().say(GameText.COME_AGAIN.text());
        ui.changeState(GameState.PLAY);
    }

    // One each time Enter is pressed, so some can be kept to throw
    private void sellBottle() {
        try {
            int paid = trade.sellSupplies(player.wallet(), player.pouch(), Ammo.BOTTLE, EmptyBottle.PRICE);
            events.playSound(SoundId.COIN);
            ui.setDialogue(GameText.BOTTLE_SOLD.formatted(paid, player.pouch().count(Ammo.BOTTLE)));
        } catch (BusinessException e) {
            ui.setDialogue(GameText.problem(e.error()).text());
        }
    }

    private void buySelectedItem() {
        Entity merchant = ui.merchant;
        int itemIndex = UiState.itemIndexOnSlot(ui.merchantSlotCol, ui.merchantSlotRow);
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
            rejectTrade(GameText.problem(e.error()).text());
        }
    }

    private void sellSelectedItem() {
        int itemIndex = UiState.itemIndexOnSlot(ui.playerSlotCol, ui.playerSlotRow);
        if (!player.inventory().hasItemAt(itemIndex)) {
            return; // Empty slot
        }
        try {
            boolean equipped = player.isEquipped(player.inventory().get(itemIndex));
            trade.sell(player.wallet(), player.inventory(), itemIndex, equipped);
        } catch (BusinessException e) {
            ui.selectedOption = 0;
            rejectTrade(GameText.problem(e.error()).text());
        }
    }

    // Back to the Buy/Sell/Leave page and explain why with a dialogue
    private void rejectTrade(String reason) {
        ui.subState = SELECT;
        showDialogue(reason);
    }

    private void showDialogue(String text) {
        events.showDialogue(text);
    }

    private void backOnEscape(GameAction action) {
        if (action == GameAction.MENU) {
            ui.subState = SELECT;
        }
    }
}
