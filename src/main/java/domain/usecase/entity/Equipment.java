package domain.usecase.entity;

import java.util.Objects;
import java.util.Optional;

import domain.usecase.item.Boots;
import domain.usecase.item.BulletproofVest;
import domain.usecase.item.Item;
import domain.usecase.item.Overheat;
import domain.usecase.item.Shield;
import domain.usecase.item.Weapon;

/**
 * The weapon and the shield the player has in hand, and the vest and boots they may wear. The first two are always set,
 * and the types make it impossible to hold a key as a weapon.
 */
public class Equipment {

    private Weapon weapon;
    private Shield shield;
    private BulletproofVest vest;
    private Boots boots;

    /**
     * @throws NullPointerException if an argument is null
     */
    public Equipment(Weapon weapon, Shield shield) {
        equip(weapon);
        equip(shield);
    }

    public Weapon weapon() {
        return weapon;
    }

    public Shield shield() {
        return shield;
    }

    /**
     * Replaces the weapon in hand.
     *
     * @throws NullPointerException if weapon is null
     */
    public final void equip(Weapon weapon) {
        this.weapon = Objects.requireNonNull(weapon, "weapon");
    }

    /**
     * Replaces the shield in hand.
     *
     * @throws NullPointerException if shield is null
     */
    public final void equip(Shield shield) {
        this.shield = Objects.requireNonNull(shield, "shield");
    }

    /** @return the vest worn; empty if there is none */
    public Optional<BulletproofVest> vest() {
        return Optional.ofNullable(vest);
    }

    /**
     * Puts the vest on, or takes it off if it was the one worn.
     *
     * @param chosen not null
     */
    public void wear(BulletproofVest chosen) {
        Objects.requireNonNull(chosen, "chosen");
        vest = chosen == vest ? null : chosen;
    }

    /** @return the boots worn; empty if there are none */
    public Optional<Boots> boots() {
        return Optional.ofNullable(boots);
    }

    /**
     * Puts the boots on, or takes them off if they were the ones worn.
     *
     * @param chosen not null
     */
    public void wear(Boots chosen) {
        Objects.requireNonNull(chosen, "chosen");
        boots = chosen == boots ? null : chosen;
    }

    /**
     * Hot tools cool down, the one in hand and those in the bag.
     *
     * @param carried the items in the bag, not null
     * @param ticks   how many frames of cooling, &gt;= 0
     */
    public void coolDown(Iterable<Item> carried, int ticks) {
        for (int i = 0; i < ticks; i++) {
            weapon.overheat().ifPresent(Overheat::tick);
            for (Item item : carried) {
                if (item instanceof Weapon tool && tool != weapon) {
                    tool.overheat().ifPresent(Overheat::tick);
                }
            }
        }
    }

    /** True if the item is the weapon or the shield in hand, or the vest or boots worn. */
    public boolean isEquipped(Item item) {
        return item != null && (item == weapon || item == shield || item == vest || item == boots);
    }
}
