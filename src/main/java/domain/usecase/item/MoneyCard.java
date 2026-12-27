package domain.usecase.item;

import domain.model.game.ItemId;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** A prepaid card that robots carry: each one loads $50 or more on it. */
public class MoneyCard extends Cash {

    private static final int UNIT = 50;

    public MoneyCard(Surroundings game) {
        super(game, UNIT, "objects/money_card");
        name = GameText.MONEY_CARD;
    }

    @Override
    public ItemId id() {
        return ItemId.MONEY_CARD;
    }
}
