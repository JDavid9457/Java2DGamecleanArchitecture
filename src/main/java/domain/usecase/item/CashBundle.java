package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.gateways.GameEvents;
import domain.usecase.text.GameText;

/** A wad of bills worth $100, hidden in out-of-the-way places. */
public class CashBundle extends Cash {

    private static final int AMOUNT = 100;

    public CashBundle(GameEvents events) {
        super(events, AMOUNT, "objects/cash_bundle");
        name = GameText.CASH_BUNDLE;
    }

    @Override
    public ItemId id() {
        return ItemId.CASH_BUNDLE;
    }
}
