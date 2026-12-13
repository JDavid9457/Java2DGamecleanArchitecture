package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.text.GameText;

/** Picked up on touch: gives mana. Its images are also used by the mana bar. */
public class ManaCrystal extends Pickup {

    private static final String MANACRYSTAL_FULL_IMAGE = "objects/manacrystal_full";
    private static final String MANACRYSTAL_BLANK_IMAGE = "objects/manacrystal_blank";
    private static final int MANA = 1;

    public ManaCrystal(GameContext game) {
        super(game);
        name = GameText.MANA_CRYSTAL;
        down1 = Sprite.tile(MANACRYSTAL_FULL_IMAGE);
        image = down1;
        image2 = Sprite.tile(MANACRYSTAL_BLANK_IMAGE);
    }

    @Override
    protected void applyTo(Player player) {
        events().playSound(SoundId.POWER_UP);
        events().showMessage(GameText.MANA_GAINED.formatted(MANA));
        player.mana().restore(MANA);
    }

    @Override
    public ItemId id() {
        return ItemId.MANA_CRYSTAL;
    }
}
