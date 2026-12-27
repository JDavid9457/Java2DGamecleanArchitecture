package domain.usecase.entity;

import java.util.Objects;

import domain.usecase.item.Item;
import domain.usecase.item.Overheat;
import domain.usecase.item.Shield;
import domain.usecase.item.Weapon;

/**
 * The weapon and the shield the player has in hand. Both are always set,
 * and the types make it impossible to hold a key as a weapon.
 */
public class Equipment {

    private Weapon weapon;
    private Shield shield;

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

    /** True if the item is the weapon or the shield in hand. */
    public boolean isEquipped(Item item) {
        return item != null && (item == weapon || item == shield);
    }
}
