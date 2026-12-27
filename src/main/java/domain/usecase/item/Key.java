package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** Carried in the inventory. It has no use yet: selecting it says so. */
public class Key extends Item {

    private static final String KEY_IMAGE = "objects/key";
    private static final int PRICE = 100;

    public Key(Surroundings game) {
        super(game);
        name = GameText.KEY;
        down1 = Sprite.tile(KEY_IMAGE);
        description = GameText.itemDescription(name, GameText.KEY_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public ItemId id() {
        return ItemId.KEY;
    }
}
