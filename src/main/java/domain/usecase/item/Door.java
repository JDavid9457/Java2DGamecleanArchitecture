package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** Fixed to the map and solid: it blocks the way. Not placed in any map yet. */
public class Door extends Item {

    private static final String DOOR_IMAGE = "objects/door";

    public Door(Surroundings game) {
        super(game);
        name = GameText.DOOR;
        down1 = Sprite.tile(DOOR_IMAGE);
        collision = true;
    }

    @Override
    public boolean pickUp(Player player) {
        return false;
    }

    @Override
    public ItemId id() {
        return ItemId.DOOR;
    }
}
