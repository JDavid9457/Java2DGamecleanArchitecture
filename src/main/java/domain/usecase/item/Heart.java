package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.text.GameText;

/** Picked up on touch: gives life. Its images are also used by the life bar. */
public class Heart extends Pickup {

    private static final String HEART_FULL_IMAGE = "objects/heart_full";
    private static final String HEART_HALF_IMAGE = "objects/heart_half";
    private static final String HEART_BLANK_IMAGE = "objects/heart_blank";
    private static final int LIFE = 2;

    public Heart(GameContext game) {
        super(game);
        name = GameText.HEART;
        down1 = Sprite.tile(HEART_FULL_IMAGE);
        image = down1;
        image2 = Sprite.tile(HEART_HALF_IMAGE);
        image3 = Sprite.tile(HEART_BLANK_IMAGE);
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
