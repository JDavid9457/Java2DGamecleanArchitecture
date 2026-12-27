package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.gateways.GameEvents;
import domain.usecase.text.GameText;

/** Carried in the inventory. Not placed in any map yet. */
public class Boots extends Item {

    private static final String BOOTS_IMAGE = "objects/boots";

    public Boots(GameEvents events) {
        super(events);
        name = GameText.BOOTS;
        image = Sprite.tile(BOOTS_IMAGE);
    }

    @Override
    public ItemId id() {
        return ItemId.BOOTS;
    }
}
