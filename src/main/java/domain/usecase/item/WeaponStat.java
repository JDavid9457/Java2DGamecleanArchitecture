package domain.usecase.item;

/** What can be improved in a weapon, one level at a time. */
public enum WeaponStat {
    /** How much each hit or bullet hurts. */
    DAMAGE,
    /** How far it pushes whoever it hits. */
    POWER,
    /** How many hits or shots a second. */
    RATE,
    /** How far its bullets fly: only guns have it. */
    RANGE
}
