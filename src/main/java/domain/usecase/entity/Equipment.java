package domain.usecase.entity;

import java.util.Objects;

import domain.usecase.item.Item;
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

    /** True if the item is the weapon or the shield in hand. */
    public boolean isEquipped(Item item) {
        return item != null && (item == weapon || item == shield);
    }
}
