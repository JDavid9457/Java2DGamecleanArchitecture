package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** One shot each time Enter is pressed, about three a second. Sold by the merchant. */
public class Pistol extends Gun {

    private static final String PISTOL_IMAGE = "objects/pistol";
    private static final String SHOOT_IMAGES = "player/boy_pistol";
    private static final WeaponStats STATS = new WeaponStats(3, 30, 2);
    private static final SwingTiming RECOIL = new SwingTiming(3, 18);
    private static final int PRICE = 400;

    public Pistol(Surroundings game) {
        super(game, STATS, SHOOT_IMAGES);
        name = GameText.PISTOL;
        down1 = Sprite.tile(PISTOL_IMAGE);
        description = GameText.itemDescription(name, GameText.PISTOL_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public boolean isAutomatic() {
        return false;
    }

    @Override
    public SwingTiming swingTiming() {
        return RECOIL;
    }

    @Override
    public ItemId id() {
        return ItemId.PISTOL;
    }
}
