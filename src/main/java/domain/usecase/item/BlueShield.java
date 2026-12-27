package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** A shield sold by the merchant: it defends twice as much as the wooden one. */
public class BlueShield extends Shield {

    private static final String SHIELD_BLUE_IMAGE = "objects/shield_blue";
    private static final int DEFENSE_VALUE = 2;
    private static final int PRICE = 250;

    public BlueShield(Surroundings game) {
        super(game, DEFENSE_VALUE);
        name = GameText.BLUE_SHIELD;
        down1 = Sprite.tile(SHIELD_BLUE_IMAGE);
        description = GameText.itemDescription(name, GameText.BLUE_SHIELD_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public ItemId id() {
        return ItemId.BLUE_SHIELD;
    }
}
