package domain.usecase.input;

import domain.model.exceptions.BusinessException;
import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.GameState;
import domain.model.game.SoundId;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.gateway.GameControls;
import domain.usecase.item.EmptyBottleUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.PickupUseCase;
import domain.usecase.trade.TradeUseCase;
import domain.usecase.workshop.WorkshopUseCase;

/** Trading with a merchant: choose what to do with them, then buy or sell items, or have weapons improved. */
public class TradeInputUseCase extends StateInputUseCase {

    // Pages of the trade screen (ui.subState)
    public static final int SELECT = 0;
    public static final int BUY = 1;
    public static final int SELL = 2;

    /** The first of the options of the SELECT page (ui.selectedOption), whoever trades. */
    public static final int BUY_OPTION = 0;

    private final PlayerUseCase playerUseCase;
    private final GameEvents events;
    private final TradeUseCase trade;
    private final WorkshopUseCase workshopUseCase;
    private final ItemCatalogUseCase catalog;

    /**
     * @param desk menus and sounds, not null
     * @param game what it changes, not null
     */
    public TradeInputUseCase(MenuDeskUseCase desk, GameControls game) {
        super(desk);
        this.playerUseCase = game.player();
        this.trade = new TradeUseCase(game.tradeRules());
        this.events = game.events();
        this.workshopUseCase = game.workshop();
        this.catalog = new ItemCatalogUseCase(events);
    }

    @Override
    public void handle(GameAction action) {
        switch (ui.subState) {
            case SELECT:
                moveMenuCursor(action, ui.merchant.options().size() - 1, true);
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
        switch (ui.merchant.options().get(ui.selectedOption)) {
            case BUY -> ui.subState = BUY;
            case SELL -> ui.subState = SELL;
            case IMPROVE -> improveWeapons();
            case LEAVE -> leave();
        }
    }

    private void improveWeapons() {
        if (workshopUseCase.openAtTheShop(playerUseCase.weapon())) {
            WorkshopInputUseCase.open(ui);
        } else {
            ui.setDialogue(GameText.NO_WEAPON_TO_IMPROVE.text());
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
        trade.sellSupplies(playerUseCase.wallet(), playerUseCase.pouch(), Ammo.BOTTLE, EmptyBottleUseCase.PRICE);
        events.playSound(SoundId.COIN);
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
            // After the bag come the empty bottles; any other slot is empty
            if (itemIndex < playerUseCase.belongings().forSale().size()) {
                sellBottle();
            }
            return;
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
