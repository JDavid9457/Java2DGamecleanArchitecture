package domain.model.game;

/** What the player carries to throw or shoot, and how many of each at most. */
public enum Ammo {
    /** Small stones from broken rocks (G): they knock out. */
    STONE(99),
    /** Empty bottles (B): they make dizzy. */
    BOTTLE(20),
    /** Bullets for the pistol and the machine gun. */
    BULLET(300),
    /** Charges for the laser gun. */
    BATTERY(100),
    /** Grenades (E): they blow up a moment after they are thrown. */
    GRENADE(20),
    /** Molotov cocktails (Q): they set the ground on fire. */
    MOLOTOV(20);

    private final int max;

    Ammo(int max) {
        this.max = max;
    }

    /** @return the most that can be carried, &gt;= 1 */
    public int max() {
        return max;
    }
}
