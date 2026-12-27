package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** Picked up on touch: gives life. Its images are also used by the life bar. */
public class Heart extends Pickup {

    public static final Sprite FULL = Sprite.tile("objects/heart_full");
    public static final Sprite HALF = Sprite.tile("objects/heart_half");
    public static final Sprite BLANK = Sprite.tile("objects/heart_blank");
    private static final int LIFE = 2;

    public Heart(Surroundings game) {
        super(game);
        name = GameText.HEART;
        down1 = FULL;
    }

    @Override
    protected void applyTo(Player player) {
        events().playSound(SoundId.POWER_UP);
        events().showMessage(GameText.LIFE_GAINED.formatted(LIFE));
        player.life().restore(LIFE);
    }

    @Override
    public ItemId id() {
        return ItemId.HEART;
    }
}
