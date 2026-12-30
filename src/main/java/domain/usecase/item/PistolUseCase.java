package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.item.Muzzle;
import domain.model.item.SwingTiming;
import domain.model.item.WeaponStats;
import domain.model.text.GameText;

/** One shot each time Enter is pressed, about three a second. Sold by the merchant. */
public class PistolUseCase extends GunUseCase {

    private static final String PISTOL_IMAGE = "objects/pistol";
    private static final String SHOOT_IMAGES = "player/boy_pistol";
    private static final WeaponStats STATS = new WeaponStats(3, 30, 2);
    private static final SwingTiming RECOIL = new SwingTiming(3, 18);
    private static final Muzzle MUZZLE = new Muzzle(25, 13, 38, 2);
    private static final int PRICE = 400;

    public PistolUseCase(GameEvents events) {
        super(events, STATS, SHOOT_IMAGES);
        name = GameText.PISTOL;
        image = Sprite.tile(PISTOL_IMAGE);
        description = GameText.itemDescription(name, GameText.PISTOL_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public boolean isAutomatic() {
        return false;
    }

    @Override
    public Muzzle muzzle() {
        return MUZZLE;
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
