package domain.usecase.item;

import domain.model.game.Ammo;
import domain.model.game.SoundId;
import domain.model.game.gateway.GameEvents;
import domain.model.item.Muzzle;
import domain.model.item.WeaponStat;
import domain.model.item.WeaponStats;
import domain.model.text.GameText;
import domain.usecase.item.gateway.ItemUser;

/**
 * A firearm: with it in hand Enter shoots instead of swinging (one bullet, or
 * one battery charge, from the pouch each shot). How fast it shoots is how long its
 * {@link #swingTiming()} lasts: the recoil. An automatic one keeps shooting
 * while Enter is held.
 */
public abstract class GunUseCase extends WeaponUseCase {

    /** Rounds left in the gun of someone who has fallen. */
    public static final int LEFT_IN_IT = 10;

    // How far a bullet flies, and what each level of range adds, in tiles
    private static final double BULLET_TILES = 28.0 / 3;
    private static final double RANGE_STEP = 1;
    // From how far a shot is heard, in tiles
    private static final int BANG_TILES = 8;

    private boolean lost;

    /**
     * @param events         the game
     * @param stats         attack value of each bullet, reach (unused) and how far a bullet pushes
     * @param attackSprites base name of the player's shooting images with this gun
     */
    protected GunUseCase(GameEvents events, WeaponStats stats, String attackSprites) {
        super(events, stats, attackSprites);
    }

    /** Someone has just lost it: whoever already has one only wants the bullets left in it. */
    public final void loseHold() {
        lost = true;
    }

    @Override
    public final boolean pickUp(ItemUser user) {
        boolean hasOne = user.inventory().items().stream().anyMatch(item -> item.id() == id());
        if (lost && hasOne) {
            user.pouch().add(ammo(), LEFT_IN_IT);
            events().playSound(SoundId.COIN);
            events().showMessage(GameText.SPARE_AMMO.formatted(name(), LEFT_IN_IT));
            return true;
        }
        super.pickUp(user);
        lost = false;
        return true;
    }

    /** @return what it shoots; bullets by default */
    public Ammo ammo() {
        return Ammo.BULLET;
    }

    /** @return how far its shots fly as it was made, in tiles, &gt; 0 */
    protected double shotTiles() {
        return BULLET_TILES;
    }

    /** @return how far its shots fly with what has been improved in it, in tiles */
    public final double rangeTiles() {
        return measure(WeaponStat.RANGE, tuning().level(WeaponStat.RANGE));
    }

    @Override
    public final double measure(WeaponStat stat, int level) {
        return stat == WeaponStat.RANGE ? shotTiles() + level * RANGE_STEP : super.measure(stat, level);
    }

    @Override
    public final boolean hasStat(WeaponStat stat) {
        return true;
    }

    /** Only those that fire bullets: a shotgun or a laser has nowhere to screw it on. */
    @Override
    public final boolean canBeSilenced() {
        return ammo() == Ammo.BULLET;
    }

    /** @return from how far its shots are heard by whoever hunts the player, in tiles; 0 if nobody hears them */
    public final int noiseTiles() {
        return tuning().isSilenced() ? 0 : bangTiles();
    }

    /** @return from how far a shot is heard with no silencer, in tiles, &gt;= 0 */
    protected int bangTiles() {
        return BANG_TILES;
    }

    /** @return what is heard now: a silencer turns the bang into a puff */
    public final SoundId currentSound() {
        return tuning().isSilenced() ? SoundId.SILENCED_SHOT : shotSound();
    }

    /** @return how each shot sounds with no silencer */
    public SoundId shotSound() {
        return SoundId.GUNSHOT;
    }

    /** @return where its shots come out, in the hands of the player; never null */
    public abstract Muzzle muzzle();

    /** True if holding Enter keeps it shooting (the machine gun). */
    public abstract boolean isAutomatic();

    /** @return false if it only works with its own ammunition (the laser gun) */
    public boolean takesSpecialRounds() {
        return true;
    }

    /** @return how many pellets fly on each side of the main one, &gt;= 0; most guns fire just one bullet */
    public int sidePellets() {
        return 0;
    }

    @Override
    public final boolean hitsUpClose() {
        return false;
    }
}
