package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/**
 * An old computer fixed to the map, where the player saves the game: facing
 * it and pressing Enter opens the list of slots to choose where. It is solid
 * and cannot be taken.
 */
public class SavePointUseCase extends ItemUseCase {

    private static final String SAVE_POINT_IMAGE = "objects/save_point";

    public SavePointUseCase(GameEvents events) {
        super(events);
        name = GameText.SAVE_POINT;
        image = Sprite.tile(SAVE_POINT_IMAGE);
        solid = true;
    }

    @Override
    public boolean pickUp(ItemUser user) {
        return false;
    }

    /** Opens the list of slots to choose where to save. */
    @Override
    public boolean interact(ItemUser user) {
        user.chooseSaveSlot();
        return true;
    }

    @Override
    public ItemId id() {
        return ItemId.SAVE_POINT;
    }
}
