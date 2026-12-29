package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.gateways.GameEvents;
import domain.usecase.text.GameText;
import domain.usecase.text.StoryText;

/** What a tree leaves when it falls. */
public class Wood extends Item {

    private static final int PRICE = 4;

    public Wood(GameEvents events) {
        super(events);
        name = StoryText.WOOD;
        description = GameText.itemDescription(name, StoryText.WOOD_DESCRIPTION);
        image = Sprite.tile("objects/wood");
        price = PRICE;
    }

    @Override
    public ItemId id() {
        return ItemId.WOOD;
    }
}
