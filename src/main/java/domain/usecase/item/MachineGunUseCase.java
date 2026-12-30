package domain.usecase.item;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.item.Muzzle;
import domain.model.item.SwingTiming;
import domain.model.item.WeaponStats;
import domain.model.text.GameText;

/**
 * Keeps shooting while Enter is held, about ten bullets a second, each a bit
 * weaker than the pistol's. It goes through bullets fast. Sold by the merchant.
 */
public class MachineGunUseCase extends GunUseCase {

    private static final String MACHINE_GUN_IMAGE = "objects/machine_gun";
    private static final String SHOOT_IMAGES = "player/boy_mgun";
    private static final WeaponStats STATS = new WeaponStats(2, 30, 1);
    private static final SwingTiming RECOIL = new SwingTiming(2, 6);
    private static final int SLOWDOWN = 1;
    private static final Muzzle MUZZLE = new Muzzle(37, 8, 49, 14);
    private static final int PRICE = 900;

    public MachineGunUseCase(GameEvents events) {
        super(events, STATS, SHOOT_IMAGES);
        name = GameText.MACHINE_GUN;
        image = Sprite.tile(MACHINE_GUN_IMAGE);
        description = GameText.itemDescription(name, GameText.MACHINE_GUN_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public boolean isAutomatic() {
        return true;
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
    public int slowdown() {
        return SLOWDOWN;
    }

    @Override
    public ItemId id() {
        return ItemId.MACHINE_GUN;
    }
}
