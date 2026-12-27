package domain.usecase.item;

import domain.model.game.ItemId;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** The smallest money: $5. Monsters often drop one. */
public class BronzeCoin extends Cash {

    private static final int AMOUNT = 5;

    public BronzeCoin(Surroundings game) {
        super(game, AMOUNT, "objects/coin_bronze");
        name = GameText.BRONZE_COIN;
    }

    @Override
    public ItemId id() {
        return ItemId.BRONZE_COIN;
    }
}
