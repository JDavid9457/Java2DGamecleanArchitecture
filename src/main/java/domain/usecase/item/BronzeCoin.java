package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.gateways.GameEvents;
import domain.usecase.text.GameText;

/** The smallest money: $5. Monsters often drop one. */
public class BronzeCoin extends Cash {

    private static final int AMOUNT = 5;

    public BronzeCoin(GameEvents events) {
        super(events, AMOUNT, "objects/coin_bronze");
        name = GameText.BRONZE_COIN;
    }

    @Override
    public ItemId id() {
        return ItemId.BRONZE_COIN;
    }
}
