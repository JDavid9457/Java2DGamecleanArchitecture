package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;
import domain.model.text.StoryText;

/** A coil from the plane: it conducts, so nobody sells it any more. */
public class CopperWireUseCase extends ItemUseCase {

    private static final int PRICE = 12;

    public CopperWireUseCase(GameEvents events) {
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
