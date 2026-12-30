package domain.usecase.item;

import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.item.Muzzle;
import domain.model.item.SwingTiming;
import domain.model.item.WeaponStats;
import domain.model.text.GameText;

/**
 * Shoots energy instead of bullets: one battery charge a shot, not very fast.
 * Machines cannot take it and blow up. Sold by the merchant, and not cheap.
 */
public class LaserGunUseCase extends GunUseCase {

    private static final String LASER_GUN_IMAGE = "objects/laser_gun";
    private static final String SHOOT_IMAGES = "player/boy_laser";
    private static final WeaponStats STATS = new WeaponStats(4, 30, 0);
    private static final SwingTiming RECOIL = new SwingTiming(4, 28);
    // It hums, it does not bang
    private static final int HUM_TILES = 4;
    private static final Muzzle MUZZLE = new Muzzle(31, 8, 44, 10);
    private static final int PRICE = 800;

    public LaserGunUseCase(GameEvents events) {
        super(events, STATS, SHOOT_IMAGES);
        name = GameText.LASER_GUN;
        image = Sprite.tile(LASER_GUN_IMAGE);
        description = GameText.itemDescription(name, GameText.LASER_GUN_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public boolean isAutomatic() {
        return false;
    }

    @Override
    public Ammo ammo() {
        return Ammo.BATTERY;
    }

    @Override
    public boolean takesSpecialRounds() {
        return false;
    }

    @Override
    protected int bangTiles() {
        return HUM_TILES;
    }

    @Override
    public SoundId shotSound() {
        return SoundId.LASER;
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
        return ItemId.LASER_GUN;
    }
}
