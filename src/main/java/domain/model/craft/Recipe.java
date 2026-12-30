package domain.model.craft;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import domain.model.game.Ammo;
import domain.model.game.ItemId;

/** What can be made out of what is found around, where, and what it takes: a new one is one line here. */
public enum Recipe {
    MOLOTOVS(Bench.GADGETS, ItemId.MOLOTOVS, Ingredient.of(Ammo.BOTTLE, 3), Ingredient.of(ItemId.LIQUOR, 1)),
    GRENADES(Bench.GADGETS, ItemId.GRENADES, Ingredient.of(Ammo.STONE, 9), Ingredient.of(Ammo.BULLET, 15)),
    FIRE_ROUNDS(Bench.GADGETS, ItemId.FIRE_ROUNDS, Ingredient.of(Ammo.BULLET, 10), Ingredient.of(ItemId.LIQUOR, 1)),
    AXE(Bench.GADGETS, ItemId.AXE, Ingredient.of(ItemId.WOOD, 5), Ingredient.of(Ammo.STONE, 10)),
    PICKAXE(Bench.GADGETS, ItemId.PICKAXE, Ingredient.of(ItemId.WOOD, 5), Ingredient.of(Ammo.STONE, 12),
            Ingredient.of(ItemId.SILVER_ORE, 1)),
    BOOTS(Bench.GADGETS, ItemId.BOOTS, Ingredient.of(ItemId.PELT, 2)),
    VEST(Bench.GADGETS, ItemId.VEST, Ingredient.of(ItemId.PELT, 2), Ingredient.of(ItemId.SILVER_ORE, 1)),
    BLUE_SHIELD(Bench.GADGETS, ItemId.BLUE_SHIELD, Ingredient.of(ItemId.WOOD, 4),
            Ingredient.of(ItemId.SILVER_ORE, 4), Ingredient.of(ItemId.GOLD_NUGGET, 2)),
    /** Not a thing: every robot of the player is as good as new. */
    REPAIR(Bench.ROBOTS, null, Ingredient.of(Ammo.BATTERY, 10)),
    BATTERY(Bench.ROBOTS, ItemId.BATTERY, Ingredient.of(ItemId.SILVER_ORE, 1), Ingredient.of(Ammo.BOTTLE, 1)),
    SHOCK_ROUNDS(Bench.ROBOTS, ItemId.SHOCK_ROUNDS, Ingredient.of(Ammo.BULLET, 10), Ingredient.of(Ammo.BATTERY, 5)),
    FLASHLIGHT(Bench.ROBOTS, ItemId.FLASHLIGHT, Ingredient.of(ItemId.SILVER_ORE, 2),
            Ingredient.of(Ammo.BATTERY, 5), Ingredient.of(Ammo.BOTTLE, 1)),
    WEAPON_KIT(Bench.ROBOTS, ItemId.WEAPON_KIT, Ingredient.of(ItemId.SILVER_ORE, 3),
            Ingredient.of(ItemId.GOLD_NUGGET, 2)),
    SILENCER(Bench.ROBOTS, ItemId.SILENCER, Ingredient.of(ItemId.SILVER_ORE, 6), Ingredient.of(ItemId.PELT, 2)),
    CHAINSAW(Bench.ROBOTS, ItemId.CHAINSAW, Ingredient.of(ItemId.WOOD, 5), Ingredient.of(ItemId.SILVER_ORE, 4),
            Ingredient.of(ItemId.GOLD_NUGGET, 2)),
    LASER_GUN(Bench.ROBOTS, ItemId.LASER_GUN, Ingredient.of(ItemId.GOLD_NUGGET, 4), Ingredient.of(ItemId.RUBY, 2),
            Ingredient.of(Ammo.BATTERY, 30));

    private final Bench bench;
    private final ItemId result;
    private final List<Ingredient> ingredients;

    Recipe(Bench bench, ItemId result, Ingredient... ingredients) {
        this.bench = bench;
        this.result = result;
        this.ingredients = List.of(ingredients);
    }

    /** @return those of that bench, in order */
    public static List<Recipe> of(Bench bench) {
        return Arrays.stream(values()).filter(recipe -> recipe.bench == bench).toList();
    }

    /** @return what comes out; empty if it is not a thing */
    public Optional<ItemId> result() {
        return Optional.ofNullable(result);
    }

    /** @return what it takes, never empty */
    public List<Ingredient> ingredients() {
        return ingredients;
    }
}
