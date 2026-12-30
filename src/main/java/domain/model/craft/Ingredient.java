package domain.model.craft;

import java.util.Objects;
import java.util.Optional;

import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.validation.Preconditions;

/**
 * So many of something that is carried, to make another thing with them.
 *
 * @param item   what it is, if it is carried in the bag; else empty
 * @param supply what it is, if it is carried in the pouch; else empty
 * @param amount how many it takes, &gt;= 1
 */
public record Ingredient(Optional<ItemId> item, Optional<Ammo> supply, int amount) {

    /** @throws IllegalArgumentException if it is not one of both things, or the amount is less than 1 */
    public Ingredient {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(supply, "supply");
        Preconditions.requirePositive(amount, "amount");
        if (item.isPresent() == supply.isPresent()) {
            throw new IllegalArgumentException("It is either in the bag or in the pouch");
        }
    }

    static Ingredient of(ItemId item, int amount) {
        return new Ingredient(Optional.of(item), Optional.empty(), amount);
    }

    static Ingredient of(Ammo supply, int amount) {
        return new Ingredient(Optional.empty(), Optional.of(supply), amount);
    }
}
