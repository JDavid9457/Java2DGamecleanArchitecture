package domain.usecase.item;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** Picked up on touch: gives mana. Its images are also used by the mana bar. */
public class ManaCrystalUseCase extends PickupUseCase {

    public static final Sprite FULL = Sprite.tile("objects/manacrystal_full");
    public static final Sprite BLANK = Sprite.tile("objects/manacrystal_blank");
    private static final int MANA = 1;

    public ManaCrystalUseCase(GameEvents events) {
        super(events);
        name = GameText.MANA_CRYSTAL;
        image = FULL;
    }

    @Override
    protected void applyTo(ItemUser user) {
        events().playSound(SoundId.POWER_UP);
        events().showMessage(GameText.MANA_GAINED.formatted(MANA));
        user.mana().restore(MANA);
    }

    @Override
    public ItemId id() {
        return ItemId.MANA_CRYSTAL;
    }
}
