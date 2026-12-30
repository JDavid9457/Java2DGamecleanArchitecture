package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** A wad of bills worth $100, hidden in out-of-the-way places. */
public class CashBundleUseCase extends CashUseCase {

    private static final int AMOUNT = 100;

    public CashBundleUseCase(GameEvents events) {
        super(events, AMOUNT, "objects/cash_bundle");
        name = GameText.CASH_BUNDLE;
    }

    @Override
    public ItemId id() {
        return ItemId.CASH_BUNDLE;
    }
}
