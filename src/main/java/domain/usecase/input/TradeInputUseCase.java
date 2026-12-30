package domain.usecase.input;

import java.util.Objects;

import domain.model.exceptions.BusinessException;
import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.GameState;
import domain.model.game.SoundId;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.EmptyBottleUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.PickupUseCase;
import domain.usecase.trade.TradeUseCase;

/** Trading with the merchant: choose Buy/Sell/Leave, then buy or sell items. */
public class TradeInputUseCase extends StateInputUseCase {

    // Pages of the trade screen (ui.subState)
    public static final int SELECT = 0;
    public static final int BUY = 1;
    public static final int SELL = 2;

    // Options of the SELECT page (ui.selectedOption)
    public static final int BUY_OPTION = 0;
    public static final int SELL_OPTION = 1;
    public static final int BOTTLES_OPTION = 2;
    public static final int LEAVE_OPTION = 3;

    private final PlayerUseCase playerUseCase;
    private final GameEvents events;
    private final TradeUseCase trade;
    private final ItemCatalogUseCase catalog;

    public TradeInputUseCase(MenuDeskUseCase desk, PlayerUseCase playerUseCase, TradeUseCase trade, GameEvents events) {
        super(desk);
        this.playerUseCase = Objects.requireNonNull(playerUseCase, "player");
        this.trade = Objects.requireNonNull(trade, "trade");
        this.events = Objects.requireNonNull(events, "events");
        this.catalog = new ItemCatalogUseCase(events);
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
            int paid = trade.sellSupplies(playerUseCase.wallet(), playerUseCase.pouch(), Ammo.BOTTLE,
                    EmptyBottleUseCase.PRICE);
            events.playSound(SoundId.COIN);
            ui.setDialogue(GameText.BOTTLE_SOLD.formatted(paid, playerUseCase.pouch().count(Ammo.BOTTLE)));
        } catch (BusinessException e) {
            ui.setDialogue(GameText.problem(e.error()).text());
        }
    }

    private void buySelectedItem() {
        EntityUseCase merchant = ui.merchant;
        int itemIndex = UiStateUseCase.itemIndexOnSlot(ui.merchantSlotCol, ui.merchantSlotRow);
        if (!merchant.inventory().hasItemAt(itemIndex)) {
            return; // Empty slot
        }
        try {
            ItemUseCase itemUseCase = merchant.inventory().get(itemIndex);
            if (itemUseCase instanceof PickupUseCase supplies) {
                trade.buyAndUse(playerUseCase.wallet(), supplies, playerUseCase);
            } else {
                // A new one of its kind: the merchant keeps showing the one on sale
                trade.buy(playerUseCase.wallet(), playerUseCase.inventory(), catalog.create(itemUseCase.id()));
            }
        } catch (BusinessException e) {
            rejectTrade(GameText.problem(e.error()).text());
        }
    }

    private void sellSelectedItem() {
        int itemIndex = UiStateUseCase.itemIndexOnSlot(ui.playerSlotCol, ui.playerSlotRow);
        if (!playerUseCase.inventory().hasItemAt(itemIndex)) {
            return; // Empty slot
        }
        try {
            boolean equipped = playerUseCase.isEquipped(playerUseCase.inventory().get(itemIndex));
            trade.sell(playerUseCase.wallet(), playerUseCase.inventory(), itemIndex, equipped);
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
