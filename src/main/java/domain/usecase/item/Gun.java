package domain.usecase.item;

import domain.usecase.entity.Surroundings;

/**
 * A firearm: with it in hand Enter shoots a bullet instead of swinging (one
 * bullet from the pouch each shot). How fast it shoots is how long its
 * {@link #swingTiming()} lasts: the recoil. An automatic one keeps shooting
 * while Enter is held.
 */
public abstract class Gun extends Weapon {

    /**
     * @param game          the game
     * @param stats         attack value of each bullet, reach (unused) and how far a bullet pushes
     * @param attackSprites base name of the player's shooting images with this gun
     */
    protected Gun(Surroundings game, WeaponStats stats, String attackSprites) {
        super(game, stats, attackSprites);
    }

    /** True if holding Enter keeps it shooting (the machine gun). */
    public abstract boolean isAutomatic();

    @Override
    public final boolean hitsUpClose() {
        return false;
    }
}
