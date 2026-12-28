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
    MOLOTOV(20),
    /** Shells of the shotgun. */
    SHELL(100),
    /** Special rounds: any gun that burns powder fires them once they are chosen (X). */
    HOLLOW_POINT(100, true),
    INCENDIARY(60, true),
    EXPLOSIVE(40, true),
    SHOCK(60, true);

    private final int max;
    private final boolean special;

    Ammo(int max) {
        this(max, false);
    }

    Ammo(int max, boolean special) {
        this.max = max;
        this.special = special;
    }

    /** @return true for the rounds that are chosen by hand instead of the usual ones of the gun */
    public boolean isSpecialRound() {
        return special;
    }

    /** @return the most that can be carried, &gt;= 1 */
    public int max() {
        return max;
    }
}
