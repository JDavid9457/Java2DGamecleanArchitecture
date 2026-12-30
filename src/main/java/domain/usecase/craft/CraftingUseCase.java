package domain.usecase.craft;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import domain.model.craft.Bench;
import domain.model.craft.Ingredient;
import domain.model.craft.Recipe;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.text.GameText;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.entity.gateway.PlayerSurroundings;
import domain.usecase.item.ItemBagUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.PickupUseCase;

/**
 * Making things out of what is carried, at the bench of someone who knows
 * how. It says what came of the last thing tried.
 */
public final class CraftingUseCase {

    private final PlayerSurroundings game;
    private final ItemCatalogUseCase catalog;
    private Bench bench = Bench.GADGETS;
    private String notice = "";

    /** @param game the place, not null */
    public CraftingUseCase(PlayerSurroundings game) {
        this.game = Objects.requireNonNull(game, "game");
        this.catalog = new ItemCatalogUseCase(game.events());
    }

    /** @param bench where the player comes to, not null */
    public void open(Bench bench) {
        this.bench = Objects.requireNonNull(bench, "bench");
        notice = bench.hello().text();
    }

    /** @return where the player is */
    public Bench bench() {
        return bench;
    }

    /** @return what came of the last thing tried; until then, what they say to whoever comes */
    public String notice() {
        return notice;
    }

    /** @return what can be made here, in order */
    public List<Recipe> recipes() {
        return Recipe.of(bench);
    }

    /** @return a new one of what comes out, to see how it is; empty if it is not a thing */
    public Optional<ItemUseCase> sampleOf(Recipe recipe) {
        return recipe.result().map(catalog::create);
    }

    /** @return a new one of that item, to see how it is */
    public ItemUseCase sampleOf(ItemId item) {
        return catalog.create(item);
    }

    /** @return how many of it the player carries */
    public int carried(Ingredient ingredient) {
        return ingredient.supply().map(player().pouch()::count)
                .orElseGet(() -> ingredient.item().map(this::inTheBag).orElse(0));
    }

    /** @return true if the player carries all it takes */
    public boolean hasAllFor(Recipe recipe) {
        return recipe.ingredients().stream().allMatch(ingredient -> carried(ingredient) >= ingredient.amount());
    }

    /**
     * Makes it: what it takes is gone, and the player gets what comes out. If something is missing, only says so.
     *
     * @param recipe one of {@link #recipes()}, not null
     */
    public void make(Recipe recipe) {
        if (!hasAllFor(recipe)) {
            refuse(GameText.CRAFT_MISSING);
            return;
        }
        sampleOf(recipe).ifPresentOrElse(made -> hand(recipe, made), () -> mendRobots(recipe));
    }

    // What they use frees slots: only if none is left does it not fit
    private void hand(Recipe recipe, ItemUseCase made) {
        boolean goesToTheBag = !(made instanceof PickupUseCase);
        if (goesToTheBag && !ItemBagUseCase.hasRoomFor(player().inventory(), made)) {
            refuse(GameText.INVENTORY_FULL);
            return;
        }
        spend(recipe);
        if (goesToTheBag) {
            ItemBagUseCase.store(player().inventory(), made);
        } else {
            made.pickUp(player());
        }
        done(GameText.CRAFT_DONE.formatted(made.name()));
    }

    // Wherever they are: they are brought to the workshop one by one
    private void mendRobots(Recipe recipe) {
        List<EntityUseCase> damaged = Arrays.stream(game.world().monsters).flatMap(Arrays::stream)
                .filter(robot -> robot != null && robot.isOnPlayersSide() && !robot.isDying())
                .filter(robot -> robot.life().current() < robot.life().max()).toList();
        if (damaged.isEmpty()) {
            refuse(GameText.CRAFT_NO_DAMAGED_ROBOT);
            return;
        }
        spend(recipe);
        damaged.forEach(robot -> robot.life().refill());
        done(GameText.CRAFT_ROBOTS_MENDED.formatted(damaged.size()));
    }

    private void spend(Recipe recipe) {
        for (Ingredient ingredient : recipe.ingredients()) {
            ingredient.supply().ifPresent(supply -> player().pouch().use(supply, ingredient.amount()));
            ingredient.item().ifPresent(item -> takeFromTheBag(item, ingredient.amount()));
        }
    }

    private void takeFromTheBag(ItemId id, int amount) {
        for (int i = 0; i < amount; i++) {
            player().inventory().items().stream().filter(item -> item.id() == id).findFirst()
                    .ifPresent(item -> ItemBagUseCase.takeOne(player().inventory(), item));
        }
    }

    private int inTheBag(ItemId id) {
        return player().inventory().items().stream().filter(item -> item.id() == id).mapToInt(ItemUseCase::amount)
                .sum();
    }

    private void done(String words) {
        game.events().playSound(SoundId.POWER_UP);
        notice = words;
    }

    private void refuse(GameText why) {
        game.events().playSound(SoundId.DRY_FIRE);
        notice = why.text();
    }

    private PlayerUseCase player() {
        return game.player();
    }
}
