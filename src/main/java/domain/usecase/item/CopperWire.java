package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.gateways.GameEvents;
import domain.usecase.text.GameText;
import domain.usecase.text.StoryText;

/** A coil from the plane: it conducts, so nobody sells it any more. */
public class CopperWire extends Item {

    private static final int PRICE = 12;

    public CopperWire(GameEvents events) {
        super(events);
        name = StoryText.COPPER_WIRE;
        description = GameText.itemDescription(name, StoryText.COPPER_WIRE_DESCRIPTION);
        image = Sprite.tile("objects/copper_wire");
        price = PRICE;
    }

    @Override
    public ItemId id() {
        return ItemId.COPPER_WIRE;
    }
}
