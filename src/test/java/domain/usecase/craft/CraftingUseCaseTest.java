package domain.usecase.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import domain.model.craft.Bench;
import domain.model.craft.Ingredient;
import domain.model.craft.Recipe;
import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.text.GameText;
import domain.model.villager.Neighbour;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.CraftingInputUseCase;
import domain.usecase.input.MenuDeskUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.NormalSwordUseCase;
import domain.usecase.item.PickupUseCase;
import domain.usecase.monster.ZombieUseCase;
import domain.usecase.villager.CrafterUseCase;

/** Bruno and Efraín turn what the player brings into something else. */
class CraftingUseCaseTest {

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final CraftingUseCase crafting = game.crafting();
    private final ItemCatalogUseCase catalog = new ItemCatalogUseCase(game.events());

    @BeforeEach
    void anEmptyBag() {
        playerUseCase.inventory().clear();
    }

    private void bringAllFor(Recipe recipe) {
        for (Ingredient ingredient : recipe.ingredients()) {
            ingredient.supply().ifPresent(supply -> playerUseCase.pouch().add(supply, ingredient.amount()));
            ingredient.item().ifPresent(id -> {
                ItemUseCase item = catalog.create(id);
                item.setAmount(ingredient.amount());
                playerUseCase.inventory().add(item);
            });
        }
    }

    @ParameterizedTest
    @EnumSource(value = Recipe.class, names = "REPAIR", mode = EnumSource.Mode.EXCLUDE)
    void withAllItTakesItIsMadeAndWhatItTookIsGone(Recipe recipe) {
        bringAllFor(recipe);
        assertTrue(crafting.hasAllFor(recipe));

        crafting.make(recipe);

        assertFalse(crafting.hasAllFor(recipe));
        ItemId id = recipe.result().orElseThrow();
        boolean pouch = crafting.sampleOf(id) instanceof PickupUseCase;
        assertEquals(pouch ? List.of() : List.of(id),
                playerUseCase.inventory().items().stream().map(ItemUseCase::id).toList());
    }

    @Test
    void theMolotovsGoToThePouch() {
        bringAllFor(Recipe.MOLOTOVS);

        crafting.make(Recipe.MOLOTOVS);

        assertEquals(3, playerUseCase.pouch().count(Ammo.MOLOTOV));
        assertEquals(0, playerUseCase.pouch().count(Ammo.BOTTLE));
    }

    @Test
    void ifSomethingIsMissingNothingIsSpent() {
        playerUseCase.pouch().add(Ammo.BOTTLE, 5);

        crafting.make(Recipe.MOLOTOVS);

        assertEquals(5, playerUseCase.pouch().count(Ammo.BOTTLE));
        assertEquals(GameText.CRAFT_MISSING.text(), crafting.notice());
    }

    @Test
    void withAFullBagNothingIsSpent() {
        bringAllFor(Recipe.AXE);
        while (!playerUseCase.inventory().isFull()) {
            playerUseCase.inventory().add(new NormalSwordUseCase(game.events()));
        }

        crafting.make(Recipe.AXE);

        assertTrue(crafting.hasAllFor(Recipe.AXE));
        assertEquals(GameText.INVENTORY_FULL.text(), crafting.notice());
    }

    // Selling what is made gives little more than selling what it took
    @ParameterizedTest
    @EnumSource(value = Recipe.class, names = "REPAIR", mode = EnumSource.Mode.EXCLUDE)
    void nobodyGetsRichMakingThings(Recipe recipe) {
        ItemUseCase made = crafting.sampleOf(recipe).orElseThrow();
        int spent = recipe.ingredients().stream().filter(ingredient -> ingredient.item().isPresent())
                .mapToInt(ingredient -> catalog.create(ingredient.item().orElseThrow()).price() * ingredient.amount())
                .sum();

        assertTrue(made instanceof PickupUseCase || made.price() <= spent + 80, made.price() + " > " + spent);
    }

    @Test
    void efrainMendsTheRobotsOfThePlayerAndNobodyElse() {
        EntityUseCase mine = new ZombieUseCase(game) {
            @Override
            public boolean isOnPlayersSide() {
                return true;
            }
        };
        EntityUseCase foe = new ZombieUseCase(game);
        Arrays.stream(game.world().monsters).forEach(map -> Arrays.fill(map, null));
        game.world().monsters[0][0] = mine;
        game.world().monsters[0][1] = foe;
        bringAllFor(Recipe.REPAIR);
        crafting.make(Recipe.REPAIR);
        assertTrue(crafting.hasAllFor(Recipe.REPAIR), "with none damaged, nothing is spent");
        Stream.of(mine, foe).forEach(who -> who.life().drain(1));

        crafting.make(Recipe.REPAIR);

        assertEquals(mine.life().max(), mine.life().current());
        assertTrue(foe.life().current() < foe.life().max());
        assertFalse(crafting.hasAllFor(Recipe.REPAIR));
    }

    @Test
    void talkingToThemOpensTheirBenchAndEscapeLeaves() {
        new CrafterUseCase(game, Neighbour.EFRAIN, Bench.ROBOTS).speak();
        assertEquals(GameState.CRAFTING, game.ui().state());
        assertEquals(Recipe.of(Bench.ROBOTS), crafting.recipes());

        new CraftingInputUseCase(new MenuDeskUseCase(game.ui(), game.audio()), crafting).handle(GameAction.MENU);

        assertEquals(GameState.PLAY, game.ui().state());
    }

    @Test
    void bothAreInTheWorkshop() {
        game.placeAllEntities();

        assertEquals(2, Arrays.stream(game.world().npcs[GameMap.HOUSE_WORKSHOP.ordinal()])
                .filter(CrafterUseCase.class::isInstance).count());
    }
}
