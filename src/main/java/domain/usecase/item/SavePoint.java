package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.text.GameText;

/**
 * An old computer fixed to the map, where the player saves the game: facing
 * it and pressing Enter asks whether to save. It is solid and cannot be taken.
 */
public class SavePoint extends Item {

    private static final String SAVE_POINT_IMAGE = "objects/save_point";

    public SavePoint(GameContext game) {
        super(game);
        name = GameText.SAVE_POINT;
        down1 = Sprite.tile(SAVE_POINT_IMAGE);
        collision = true;
    }

    @Override
    public boolean pickUp(Player player) {
        return false;
    }

    /** Asks the player whether to save the game. */
    @Override
    public boolean interact(Player player) {
        events().openSaveMenu();
        return true;
    }

    @Override
    public ItemId id() {
        return ItemId.SAVE_POINT;
    }
}
