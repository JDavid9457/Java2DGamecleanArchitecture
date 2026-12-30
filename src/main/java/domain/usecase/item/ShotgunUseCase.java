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

/** Five pellets that open like a fan: terrible up close, useless from afar, and slow to fire again. */
public class ShotgunUseCase extends GunUseCase {

    private static final String SHOTGUN_IMAGE = "objects/shotgun";
    private static final String SHOOT_IMAGES = "player/boy_shotgun";
    private static final WeaponStats STATS = new WeaponStats(6, 30, 6);
    private static final SwingTiming RECOIL = new SwingTiming(4, 40);
    private static final int SIDE_PELLETS = 2;
    private static final double PELLET_TILES = 13.0 / 3;
    private static final Muzzle MUZZLE = new Muzzle(39, 8, 52, 17);
    private static final int PRICE = 650;

    public ShotgunUseCase(GameEvents events) {
        super(events, STATS, SHOOT_IMAGES);
        name = GameText.SHOTGUN;
        image = Sprite.tile(SHOTGUN_IMAGE);
        description = GameText.itemDescription(name, GameText.SHOTGUN_DESCRIPTION);
        price = PRICE;
    }

    @Override
    public boolean isAutomatic() {
        return false;
    }

    @Override
    public Ammo ammo() {
        return Ammo.SHELL;
    }

    @Override
    public int sidePellets() {
        return SIDE_PELLETS;
    }

    @Override
    protected double shotTiles() {
        return PELLET_TILES;
    }

    @Override
    public SoundId shotSound() {
        return SoundId.SHOTGUN;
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
        return ItemId.SHOTGUN;
    }
}
