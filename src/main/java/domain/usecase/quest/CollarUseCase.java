package domain.usecase.quest;

import java.util.Optional;
import java.util.function.Function;

import domain.model.animal.PetKind;
import domain.model.errand.ErrandId;
import domain.model.game.Ammo;
import domain.model.game.GameMap;
import domain.model.game.ItemId;
import domain.model.game.Meal;
import domain.model.game.TileLocation;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;
import domain.model.text.StoryText;
import domain.model.text.gateway.WordingRepository;
import domain.usecase.item.BluePotionUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.MedkitUseCase;
import domain.usecase.item.PeltUseCase;
import domain.usecase.item.RedPotionUseCase;

/**
 * The nine animals with a collar of VEGA: who they are, where they live, what they want and what they know.
 * Those who want nothing only have something to tell.
 */
public enum CollarUseCase {
    /** The cat of the fenced town, who cannot sleep since VEGA is awake. */
    SIESTA(new Who(PetKind.CAT, "animal/cat_siesta", ErrandId.CAT_SIESTA), inWorld(42, 64),
            new Words(StoryText.SIESTA, StoryText.SIESTA_ASKS, null, StoryText.SIESTA_HINT), null),
    /** The cat of the laboratory: the coffee machine was their stove. */
    BIT(new Who(PetKind.CAT, "animal/cat_bit", ErrandId.CAT_BIT), new TileLocation(GameMap.LABORATORY.ordinal(), 12, 3),
            new Words(StoryText.BIT, StoryText.BIT_ASKS, StoryText.BIT_THANKS, StoryText.BIT_HINT),
            new Favour(SupplyUseCase.of(Ammo.BATTERY, GameText.BATTERY, 3), BluePotionUseCase::new)),
    /** The cat of Lucia's house. */
    MIGA(new Who(PetKind.CAT, "animal/cat_miga", ErrandId.CAT_MIGA), new TileLocation(GameMap.TOWN_FARM.ordinal(), 6,
            3),
            new Words(StoryText.MIGA, StoryText.MIGA_ASKS, StoryText.MIGA_THANKS, StoryText.MIGA_HINT),
            new Favour(SupplyUseCase.of(ItemId.EGG, GameText.mealName(Meal.EGG), 1), RedPotionUseCase::new)),
    /** The cat of the village, who has seen it all. */
    BIGOTES(new Who(PetKind.CAT, "animal/cat_bigotes", ErrandId.CAT_BIGOTES), inWorld(60, 54),
            new Words(StoryText.BIGOTES, StoryText.BIGOTES_ASKS, null, StoryText.BIGOTES_HINT), null),
    /** The cat of the pond, by the clearing of the crash. */
    SARDINA(new Who(PetKind.CAT, "animal/cat_sardina", ErrandId.CAT_SARDINA), inWorld(59, 31),
            new Words(StoryText.SARDINA, StoryText.SARDINA_ASKS, StoryText.SARDINA_THANKS, StoryText.SARDINA_HINT),
            new Favour(SupplyUseCase.of(Ammo.BOTTLE, GameText.BOTTLE, 1), RedPotionUseCase::new)),
    /** The cat of the edge of the desert, who spies on the soldiers. */
    DUNA(new Who(PetKind.CAT, "animal/cat_duna", ErrandId.CAT_DUNA), inWorld(74, 48),
            new Words(StoryText.DUNA, StoryText.DUNA_ASKS, null, StoryText.DUNA_HINT), null),
    /** The cat of the mouth of the mine. */
    PEPITA(new Who(PetKind.CAT, "animal/cat_pepita", ErrandId.CAT_PEPITA), inWorld(60, 40),
            new Words(StoryText.PEPITA, StoryText.PEPITA_ASKS, StoryText.PEPITA_THANKS, StoryText.PEPITA_HINT),
            new Favour(SupplyUseCase.of(Ammo.STONE, StoryText.STONES, 5), BluePotionUseCase::new)),
    /** The puppy who guards the old truck. */
    TUERCA(new Who(PetKind.DOG, "animal/puppy", ErrandId.PUPPY_TUERCA), inWorld(63, 61),
            new Words(StoryText.TUERCA, StoryText.TUERCA_ASKS, StoryText.TUERCA_THANKS, StoryText.TUERCA_HINT),
            new Favour(SupplyUseCase.of(ItemId.MEAT, GameText.mealName(Meal.MEAT), 1), MedkitUseCase::new)),
    /** The wolf who left the pack, far enough from the fenced town. */
    COLMILLO(new Who(PetKind.WOLF, "animal/wolf_collar", ErrandId.WOLF_COLMILLO), inWorld(18, 78),
            new Words(StoryText.COLMILLO, StoryText.COLMILLO_ASKS, StoryText.COLMILLO_THANKS, StoryText.COLMILLO_HINT),
            new Favour(SupplyUseCase.of(ItemId.MUSHROOM, GameText.MUSHROOM, 1), PeltUseCase::new));

    private record Who(PetKind kind, String sprites, ErrandId errand) {
    }

    // Whoever wants nothing has nothing to thank for
    private record Words(StoryText name, StoryText asks, StoryText thanks, StoryText hint) {
    }

    /**
     * @param wanted what they want, not null
     * @param gift   what they give for it, not null
     */
    record Favour(SupplyUseCase wanted, Function<GameEvents, ItemUseCase> gift) {
    }

    private final Who who;
    private final TileLocation place;
    private final Words words;
    private final Favour favour;

    CollarUseCase(Who who, TileLocation place, Words words, Favour favour) {
        this.who = who;
        this.place = place;
        this.words = words;
        this.favour = favour;
    }

    private static TileLocation inWorld(int col, int row) {
        return new TileLocation(GameMap.WORLD.ordinal(), col, row);
    }

    PetKind kind() {
        return who.kind();
    }

    String sprites() {
        return who.sprites();
    }

    ErrandId errand() {
        return who.errand();
    }

    /** @return where they live: they never go far */
    TileLocation place() {
        return place;
    }

    WordingRepository title() {
        return words.name();
    }

    /** @return what they say first: who they are, and what they want */
    String asks() {
        return words.asks().text();
    }

    /** @return something worth knowing, thanking the player first if they have done them a favour */
    String thanks() {
        return words.thanks() == null ? hint() : words.thanks().text() + WordingRepository.PAGE + hint();
    }

    String hint() {
        return words.hint().text();
    }

    /** @return what they want from the player; empty if they only want to talk */
    Optional<Favour> favour() {
        return Optional.ofNullable(favour);
    }
}
