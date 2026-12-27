package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** Fixed to the map: touching it does not take it. Not placed in any map yet. */
public class Chest extends Item {

    private static final String CHEST_IMAGE = "objects/chest";

    public Chest(Surroundings game) {
        super(game);
        name = GameText.CHEST;
        down1 = Sprite.tile(CHEST_IMAGE);
    }

    @Override
    public boolean pickUp(Player player) {
        return false;
    }

    @Override
    public ItemId id() {
        return ItemId.CHEST;
    }
}
