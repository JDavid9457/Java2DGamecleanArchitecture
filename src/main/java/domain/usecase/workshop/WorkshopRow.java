package domain.usecase.workshop;

import java.util.Optional;

import domain.usecase.item.WeaponStat;

/** What can be changed in a weapon, in the order it is shown. */
public enum WorkshopRow {
    DAMAGE(WeaponStat.DAMAGE),
    POWER(WeaponStat.POWER),
    RATE(WeaponStat.RATE),
    RANGE(WeaponStat.RANGE),
    /** Which bullets the guns fire. */
    ROUNDS(null),
    /** Put on, or taken off. */
    SILENCER(null);

    private final WeaponStat stat;

    WorkshopRow(WeaponStat stat) {
        this.stat = stat;
    }

    /** @return the number it improves, or empty if it is something else */
    public Optional<WeaponStat> stat() {
        return Optional.ofNullable(stat);
    }
}
