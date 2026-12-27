package domain.usecase.item;

import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** Lying around: picked up on touch, one more bottle to throw (B). */
public class EmptyBottle extends Pickup {

    private static final String BOTTLE_IMAGE = "objects/bottle";

    public EmptyBottle(Surroundings game) {
        super(game);
        name = GameText.BOTTLE;
        down1 = Sprite.tile(BOTTLE_IMAGE);
    }

    @Override
    protected void applyTo(Player player) {
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.BOTTLE_GAINED);
        player.pouch().add(Ammo.BOTTLE, 1);
    }

    @Override
    public ItemId id() {
        return ItemId.EMPTY_BOTTLE;
    }
}
