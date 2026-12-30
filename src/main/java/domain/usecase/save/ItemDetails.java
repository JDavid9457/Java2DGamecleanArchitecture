package domain.usecase.save;

import java.util.Map;

import domain.model.save.SaveSection;
import domain.usecase.item.BulletproofVest;
import domain.usecase.item.Item;
import domain.usecase.item.Tuning;
import domain.usecase.item.Weapon;
import domain.usecase.item.WeaponStat;

/** What makes an item different from a new one of its kind: how it was improved, or how worn it is. */
final class ItemDetails {

    // The names in the file: they must never change. "upgrades" was the only one at first
    private static final Map<WeaponStat, String> LEVELS = Map.of(WeaponStat.DAMAGE, "upgrades",
            WeaponStat.POWER, "power", WeaponStat.RATE, "rate", WeaponStat.RANGE, "range");
    private static final String SILENCED = "silenced";
    private static final String SHOTS_LEFT = "shotsLeft";

    private ItemDetails() {
    }

    /**
     * @param entry where the item is being written, not null
     * @param item  not null
     */
    static void write(SaveSection entry, Item item) {
        if (item instanceof Weapon weapon) {
            Tuning tuning = weapon.tuning();
            LEVELS.forEach((stat, name) -> entry.putInt(name, tuning.level(stat)));
            entry.putInt(SILENCED, tuning.isSilenced() ? 1 : 0);
        } else if (item instanceof BulletproofVest vest) {
            entry.putInt(SHOTS_LEFT, vest.shotsLeft());
        }
    }

    /**
     * @param entry what was written, not null; what an older save lacks stays as new
     * @param item  a new one of the same kind, not null
     */
    static void read(SaveSection entry, Item item) {
        if (item instanceof Weapon weapon) {
            Tuning tuning = weapon.tuning();
            LEVELS.forEach((stat, name) -> tuning.setLevel(stat, entry.getInt(name, 0)));
            tuning.setSilenced(entry.getInt(SILENCED, 0) == 1 && weapon.canBeSilenced());
        } else if (item instanceof BulletproofVest vest) {
            vest.setShotsLeft(entry.getInt(SHOTS_LEFT, BulletproofVest.SHOTS));
        }
    }
}
