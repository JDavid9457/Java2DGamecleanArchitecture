package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** A prepaid card that robots carry: each one loads $50 or more on it. */
public class MoneyCardUseCase extends CashUseCase {

    private static final int UNIT = 50;

    public MoneyCardUseCase(GameEvents events) {
        super(events, UNIT, "objects/money_card");
        name = GameText.MONEY_CARD;
    }

    @Override
    public ItemId id() {
        return ItemId.MONEY_CARD;
    }
}
