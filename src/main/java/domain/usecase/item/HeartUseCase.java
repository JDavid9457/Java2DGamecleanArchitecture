package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** Picked up on touch: gives life. Its images are also used by the life bar. */
public class HeartUseCase extends PickupUseCase {

    public static final Sprite FULL = Sprite.tile("objects/heart_full");
    public static final Sprite HALF = Sprite.tile("objects/heart_half");
    public static final Sprite BLANK = Sprite.tile("objects/heart_blank");
    private static final int LIFE = 2;

    public HeartUseCase(GameEvents events) {
        super(events);
        name = GameText.HEART;
        image = FULL;
    }

    @Override
    protected void applyTo(ItemUser user) {
        events().playSound(SoundId.POWER_UP);
        events().showMessage(GameText.LIFE_GAINED.formatted(LIFE));
        user.life().restore(LIFE);
    }

    @Override
    public ItemId id() {
        return ItemId.HEART;
    }
}
