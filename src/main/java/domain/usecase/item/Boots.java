package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** Carried in the inventory. Not placed in any map yet. */
public class Boots extends Item {

    private static final String BOOTS_IMAGE = "objects/boots";

    public Boots(Surroundings game) {
        super(game);
        name = GameText.BOOTS;
        down1 = Sprite.tile(BOOTS_IMAGE);
    }

    @Override
    public ItemId id() {
        return ItemId.BOOTS;
    }
}
