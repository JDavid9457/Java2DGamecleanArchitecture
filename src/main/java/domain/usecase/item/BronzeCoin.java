package domain.usecase.item;

import domain.model.game.ItemId;
import domain.usecase.GameContext;
import domain.usecase.text.GameText;

/** The smallest money: $5. Monsters often drop one. */
public class BronzeCoin extends Cash {

    private static final int AMOUNT = 5;

    public BronzeCoin(GameContext game) {
        super(game, AMOUNT, "objects/coin_bronze");
        name = GameText.BRONZE_COIN;
    }

    @Override
    public ItemId id() {
        return ItemId.BRONZE_COIN;
    }
}
