package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.gateways.GameEvents;
import domain.usecase.text.GameText;

/** Carried in the inventory. It has no use yet: selecting it says so. */
public class Key extends Item {

    private static final String KEY_IMAGE = "objects/key";
    private static final int PRICE = 100;

    public Key(GameEvents events) {
        super(events);
        name = GameText.KEY;
        image = Sprite.tile(KEY_IMAGE);
        description = GameText.itemDescription(name, GameText.KEY_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public ItemId id() {
        return ItemId.KEY;
    }
}
