package domain.contracts;

import java.util.List;

import domain.model.character.Gauge;
import domain.model.character.Inventory;
import domain.model.character.Pouch;
import domain.model.character.Wallet;
import domain.usecase.item.Boots;
import domain.usecase.item.BulletproofVest;
import domain.usecase.item.Item;
import domain.usecase.item.Shield;
import domain.usecase.item.Weapon;

/**
 * Whoever picks up and uses items, as the items see it: what they can fill,
 * give or change. The player is one.
 */
public interface ItemUser {

    /** @return life points */
    Gauge life();

    /** @return mana points */
    Gauge mana();

    /** @return the items carried */
    Inventory<Item> inventory();

    /** @return the stones, bottles and bullets carried */
    Pouch pouch();

    /** @return the money carried */
    Wallet wallet();

    /**
     * Says one of those lines out loud, any of them, in a bubble over the head.
     *
     * @param lines what can be said, at least one
     */
    void sayOneOf(List<String> lines);

    /**
     * Runs twice as fast for a while.
     *
     * @param frames how long, &gt;= 1 (60 a second)
     * @throws IllegalArgumentException if frames is less than 1
     */
    void hasten(int frames);

    /**
     * Takes this weapon in hand.
     *
     * @param weapon not null
     */
    void equip(Weapon weapon);

    /** @return true if it is past the hour of a meal and they have not eaten */
    boolean isHungry();

    /** Eats something: the hunger goes away until the next meal. */
    void eat();

    /** Drinks strong liquor: it cheers up, and too much of it makes them sick. */
    void drinkLiquor();

    /** Smokes a cigarette. */
    void smoke();

    /** Eats something that makes them see what is not there. */
    void hallucinate();

    /** @return the weapon in hand, never null */
    Weapon weapon();

    /**
     * Takes this shield in hand.
     *
     * @param shield not null
     */
    void equip(Shield shield);

    /**
     * Puts this vest on, or takes it off if it was on.
     *
     * @param vest not null
     */
    void wear(BulletproofVest vest);

    /**
     * Puts these boots on, or takes them off if they were on.
     *
     * @param boots not null
     */
    void wear(Boots boots);

    /** Opens the workshop on the weapon in hand, to improve it. */
    void openWorkshop();

    /** Opens the list of slots to save the game (at a save point). */
    void chooseSaveSlot();
}
