package domain.usecase.item;

import domain.contracts.ItemUser;
import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.gateways.GameEvents;
import domain.model.text.GameText;

/** Fixed to the map and solid: it blocks the way. Not placed in any map yet. */
public class DoorUseCase extends ItemUseCase {

    private static final String DOOR_IMAGE = "objects/door";

    public DoorUseCase(GameEvents events) {
        super(events);
        name = GameText.DOOR;
        image = Sprite.tile(DOOR_IMAGE);
        solid = true;
    }

    @Override
    public boolean pickUp(ItemUser user) {
        return false;
    }

    @Override
    public ItemId id() {
        return ItemId.DOOR;
    }
}
