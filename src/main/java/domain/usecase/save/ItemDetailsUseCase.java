package domain.usecase.save;

import java.util.Map;

import domain.model.item.WeaponStat;
import domain.model.save.SaveSection;
import domain.usecase.item.BulletproofVestUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.TuningUseCase;
import domain.usecase.item.WeaponUseCase;

/** What makes an item different from a new one of its kind: how it was improved, or how worn it is. */
final class ItemDetailsUseCase {

    // The names in the file: they must never change. "upgrades" was the only one at first
    private static final Map<WeaponStat, String> LEVELS = Map.of(WeaponStat.DAMAGE, "upgrades",
            WeaponStat.POWER, "power", WeaponStat.RATE, "rate", WeaponStat.RANGE, "range");
    private static final String SILENCED = "silenced";
    private static final String SHOTS_LEFT = "shotsLeft";

    private ItemDetailsUseCase() {
    }

    /**
     * @param entry       where the item is being written, not null
     * @param itemUseCase not null
     */
    static void write(SaveSection entry, ItemUseCase itemUseCase) {
        if (itemUseCase instanceof WeaponUseCase weaponUseCase) {
            TuningUseCase tuningUseCase = weaponUseCase.tuning();
            LEVELS.forEach((stat, name) -> entry.putInt(name, tuningUseCase.level(stat)));
            entry.putInt(SILENCED, tuningUseCase.isSilenced() ? 1 : 0);
        } else if (itemUseCase instanceof BulletproofVestUseCase vest) {
            entry.putInt(SHOTS_LEFT, vest.shotsLeft());
        }
    }

    /**
     * @param entry       what was written, not null; what an older save lacks stays as new
     * @param itemUseCase a new one of the same kind, not null
     */
    static void read(SaveSection entry, ItemUseCase itemUseCase) {
        if (itemUseCase instanceof WeaponUseCase weaponUseCase) {
            TuningUseCase tuningUseCase = weaponUseCase.tuning();
            LEVELS.forEach((stat, name) -> tuningUseCase.setLevel(stat, entry.getInt(name, 0)));
            tuningUseCase.setSilenced(entry.getInt(SILENCED, 0) == 1 && weaponUseCase.canBeSilenced());
        } else if (itemUseCase instanceof BulletproofVestUseCase vest) {
            vest.setShotsLeft(entry.getInt(SHOTS_LEFT, BulletproofVestUseCase.SHOTS));
        }
    }
}
