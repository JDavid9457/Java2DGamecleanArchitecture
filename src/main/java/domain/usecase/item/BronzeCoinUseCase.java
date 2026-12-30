package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** The smallest money: $5. Monsters often drop one. */
public class BronzeCoinUseCase extends CashUseCase {

    private static final int AMOUNT = 5;

    public BronzeCoinUseCase(GameEvents events) {
        super(events, AMOUNT, "objects/coin_bronze");
        name = GameText.BRONZE_COIN;
    }

    @Override
    public ItemId id() {
        return ItemId.BRONZE_COIN;
    }
}
