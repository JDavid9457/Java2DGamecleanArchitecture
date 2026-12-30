package domain.usecase.entity;

import java.util.Objects;
import java.util.Optional;

import domain.usecase.item.BootsUseCase;
import domain.usecase.item.BulletproofVestUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.OverheatUseCase;
import domain.usecase.item.ShieldUseCase;
import domain.usecase.item.WeaponUseCase;

/**
 * The weapon and the shield the player has in hand, and the vest and boots they may wear. The first two are always set,
 * and the types make it impossible to hold a key as a weapon.
 */
public class EquipmentUseCase {

    private WeaponUseCase weaponUseCase;
    private ShieldUseCase shieldUseCase;
    private BulletproofVestUseCase vest;
    private BootsUseCase bootsUseCase;

    /**
     * @throws NullPointerException if an argument is null
     */
    public EquipmentUseCase(WeaponUseCase weaponUseCase, ShieldUseCase shieldUseCase) {
        equip(weaponUseCase);
        equip(shieldUseCase);
    }

    public WeaponUseCase weapon() {
        return weaponUseCase;
    }

    public ShieldUseCase shield() {
        return shieldUseCase;
    }

    /**
     * Replaces the weapon in hand.
     *
     * @throws NullPointerException if weapon is null
     */
    public final void equip(WeaponUseCase weaponUseCase) {
        this.weaponUseCase = Objects.requireNonNull(weaponUseCase, "weapon");
    }

    /**
     * Replaces the shield in hand.
     *
     * @throws NullPointerException if shield is null
     */
    public final void equip(ShieldUseCase shieldUseCase) {
        this.shieldUseCase = Objects.requireNonNull(shieldUseCase, "shield");
    }

    /** @return the vest worn; empty if there is none */
    public Optional<BulletproofVestUseCase> vest() {
        return Optional.ofNullable(vest);
    }

    /**
     * Puts the vest on, or takes it off if it was the one worn.
     *
     * @param chosen not null
     */
    public void wear(BulletproofVestUseCase chosen) {
        Objects.requireNonNull(chosen, "chosen");
        vest = chosen == vest ? null : chosen;
    }

    /** @return the boots worn; empty if there are none */
    public Optional<BootsUseCase> boots() {
        return Optional.ofNullable(bootsUseCase);
    }

    /**
     * Puts the boots on, or takes them off if they were the ones worn.
     *
     * @param chosen not null
     */
    public void wear(BootsUseCase chosen) {
        Objects.requireNonNull(chosen, "chosen");
        bootsUseCase = chosen == bootsUseCase ? null : chosen;
    }

    /**
     * Hot tools cool down, the one in hand and those in the bag.
     *
     * @param carried the items in the bag, not null
     * @param ticks   how many frames of cooling, &gt;= 0
     */
    public void coolDown(Iterable<ItemUseCase> carried, int ticks) {
        for (int i = 0; i < ticks; i++) {
            weaponUseCase.overheat().ifPresent(OverheatUseCase::tick);
            for (ItemUseCase itemUseCase : carried) {
                if (itemUseCase instanceof WeaponUseCase tool && tool != weaponUseCase) {
                    tool.overheat().ifPresent(OverheatUseCase::tick);
                }
            }
        }
    }

    /** True if the item is the weapon or the shield in hand, or the vest or boots worn. */
    public boolean isEquipped(ItemUseCase itemUseCase) {
        return itemUseCase != null && (itemUseCase == weaponUseCase || itemUseCase == shieldUseCase
                || itemUseCase == vest || itemUseCase == bootsUseCase);
    }
}
