package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** Fixed to the map: touching it does not take it. Not placed in any map yet. */
public class ChestUseCase extends ItemUseCase {

    private static final String CHEST_IMAGE = "objects/chest";

    public ChestUseCase(GameEvents events) {
        super(events);
        name = GameText.CHEST;
        image = Sprite.tile(CHEST_IMAGE);
    }

    @Override
    public boolean pickUp(ItemUser user) {
        return false;
    }

    @Override
    public ItemId id() {
        return ItemId.CHEST;
    }
}
