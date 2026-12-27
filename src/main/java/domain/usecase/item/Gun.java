package domain.usecase.item;

import domain.model.game.Ammo;
import domain.model.game.SoundId;

import domain.model.gateways.GameEvents;

/**
 * A firearm: with it in hand Enter shoots instead of swinging (one bullet, or
 * one battery charge, from the pouch each shot). How fast it shoots is how long its
 * {@link #swingTiming()} lasts: the recoil. An automatic one keeps shooting
 * while Enter is held.
 */
public abstract class Gun extends Weapon {

    /**
     * @param events         the game
     * @param stats         attack value of each bullet, reach (unused) and how far a bullet pushes
     * @param attackSprites base name of the player's shooting images with this gun
     */
    protected Gun(GameEvents events, WeaponStats stats, String attackSprites) {
        super(events, stats, attackSprites);
    }

    /** @return what it shoots; bullets by default */
    public Ammo ammo() {
        return Ammo.BULLET;
    }

    /** @return how each shot sounds */
    public SoundId shotSound() {
        return SoundId.GUNSHOT;
    }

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
