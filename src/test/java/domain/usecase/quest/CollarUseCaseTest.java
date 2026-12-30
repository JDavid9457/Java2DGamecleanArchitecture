package domain.usecase.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import domain.model.errand.ErrandState;
import domain.model.game.Ammo;
import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GridSize;
import domain.model.game.Meal;
import domain.model.game.TileLocation;
import domain.model.pathfinding.GridPoint;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.ports.StoragePorts;
import domain.model.quest.QuestStep;
import domain.model.save.SaveSection;
import domain.model.text.GameText;
import domain.model.text.StoryText;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.BluePotionUseCase;
import domain.usecase.item.FoodUseCase;
import domain.usecase.item.ItemBagUseCase;
import domain.usecase.item.MushroomUseCase;
import domain.usecase.machine.AiCoreUseCase;
import domain.usecase.save.ErrandSaveUseCase;
import domain.usecase.save.QuestSaveUseCase;
import domain.usecase.world.RefugeUseCase;
import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The nine animals with a collar: their favours, what they know, and the end of the first act. */
class CollarUseCaseTest {

    private static final int TILE = 48;
    private static final int WORLD = GameMap.WORLD.ordinal();
    private static final int LABORATORY = GameMap.LABORATORY.ordinal();

    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(),
                    new StoragePorts(new ResourceMapLoader(), FakePorts.storage().saves(), FakePorts.storage()
                    .thumbnails()),
                    new FakePorts.Input(), new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(),
                    new ResourceTextRepository())),
            new UiStateUseCase(), events);
    private final PlayerUseCase playerUseCase = game.player();

    @BeforeEach
    void aNewGame() {
        TileCatalog.definitions().forEach(tile -> {
            game.tileMap().setSolid(tile.number(), tile.solid());
            game.tileMap().setWater(tile.number(), tile.water());
        });
        game.beginStory();
        game.cutscene().skip();
        game.world().goToMap(WORLD);
    }

    private QuestStep step() {
        return game.quests().step().orElseThrow();
    }

    private CollaredPetUseCase animal(CollarUseCase who) {
        return Stream.of(game.world().npcs[who.place().map()]).filter(CollaredPetUseCase.class::isInstance)
                .map(CollaredPetUseCase.class::cast).filter(pet -> pet.name().equals(who.title().text())).findFirst()
                .orElseThrow();
    }

    private String said(EntityUseCase who) {
        who.speak();
        return events.dialogues.getLast();
    }

    private EntityUseCase vega() {
        return Stream.of(game.world().npcs[LABORATORY]).filter(AiCoreUseCase.class::isInstance).findFirst()
                .orElseThrow();
    }

    private ErrandState stateOf(CollarUseCase who) {
        return game.errands().state(who.errand());
    }

    private void bring(CollarUseCase who) {
        switch (who) {
            case BIT -> playerUseCase.pouch().add(Ammo.BATTERY, 3);
            case MIGA -> ItemBagUseCase.store(playerUseCase.inventory(), new FoodUseCase(events, Meal.EGG));
            case SARDINA -> playerUseCase.pouch().add(Ammo.BOTTLE, 1);
            case PEPITA -> playerUseCase.pouch().add(Ammo.STONE, 5);
            case TUERCA -> ItemBagUseCase.store(playerUseCase.inventory(), new FoodUseCase(events, Meal.MEAT));
            case COLMILLO -> ItemBagUseCase.store(playerUseCase.inventory(), new MushroomUseCase(events));
            case SIESTA, BIGOTES, DUNA -> { /* They want nothing */ }
        }
    }

    private void help(CollarUseCase who) {
        animal(who).speak();
        if (stateOf(who) == ErrandState.ASKED) {
            bring(who);
            animal(who).speak();
        }
    }

    @ParameterizedTest
    @EnumSource(CollarUseCase.class)
    void everyAnimalIsWhereTheGuideSays(CollarUseCase who) {
        CollaredPetUseCase pet = animal(who);

        assertEquals(who.place(), new TileLocation(who.place().map(), pet.worldX() / TILE, pet.worldY() / TILE));
        assertFalse(game.tileMap().isSolid(who.place().map(), who.place().col(), who.place().row()));
    }

    @ParameterizedTest
    @EnumSource(CollarUseCase.class)
    void withoutTheTranslatorTheyOnlyMakeTheirNoise(CollarUseCase who) {
        game.quests().goTo(QuestStep.INSTALL_TRANSLATOR);
        int windows = events.dialogues.size();
        animal(who).speak();

        assertEquals(windows, events.dialogues.size());
        assertEquals(who.kind().noise().text(), animal(who).speech().line().orElseThrow());
        assertEquals(ErrandState.NOT_ASKED, stateOf(who));
    }

    @ParameterizedTest
    @EnumSource(CollarUseCase.class)
    void everyFavourIsDoneOnceAndThenTheyRepeatWhatTheyKnow(CollarUseCase who) {
        game.quests().goTo(QuestStep.MEET_ANIMALS);
        int exp = playerUseCase.growth().progress().experience().exp();
        help(who);

        assertEquals(ErrandState.DONE, stateOf(who));
        assertEquals(exp + CollarErrandUseCase.EXP, playerUseCase.growth().progress().experience().exp());
        assertTrue(events.dialogues.getLast().contains(who.hint()));
        assertEquals(who.hint(), said(animal(who)));
        assertEquals(exp + CollarErrandUseCase.EXP, playerUseCase.growth().progress().experience().exp());
    }

    @Test
    void whatTheyWantIsTakenAndTheirGiftIsGiven() {
        game.quests().goTo(QuestStep.MEET_ANIMALS);
        assertEquals(CollarUseCase.BIT.asks(), said(animal(CollarUseCase.BIT)));
        assertEquals(CollarUseCase.BIT.asks(), said(animal(CollarUseCase.BIT)));
        playerUseCase.pouch().add(Ammo.BATTERY, 4);

        assertTrue(said(animal(CollarUseCase.BIT)).startsWith(StoryText.BIT_THANKS.text()));

        assertEquals(1, playerUseCase.pouch().count(Ammo.BATTERY));
        assertTrue(playerUseCase.inventory().items().stream().anyMatch(BluePotionUseCase.class::isInstance));
    }

    @Test
    void goingUpALevelIsReadToo() {
        game.quests().goTo(QuestStep.MEET_ANIMALS);
        playerUseCase.growth().gainExp(playerUseCase.growth().progress().experience().nextLevelExp() - playerUseCase
                .growth().progress().experience().exp() - 1);
        int level = playerUseCase.growth().progress().experience().level();

        String words = said(animal(CollarUseCase.DUNA));

        assertEquals(level + 1, playerUseCase.growth().progress().experience().level());
        assertTrue(words.endsWith(GameText.LEVEL_UP.formatted(level + 1)));
    }

    @Test
    void fromTheTranslatorToTheEndOfTheAct() {
        game.quests().goTo(QuestStep.INSTALL_TRANSLATOR);
        assertEquals(StoryText.VEGA_TRANSLATOR.text(), said(vega()));
        assertEquals(StoryText.VEGA_COLLARS.text(), said(vega()));
        assertTrue(game.guide().objective().orElseThrow().endsWith("0/9"));

        for (CollarUseCase who : CollarUseCase.values()) {
            assertEquals(QuestStep.MEET_ANIMALS, step());
            help(who);
        }

        assertEquals(QuestStep.REPORT_VEGA, step());
        assertEquals(StoryText.VEGA_FAREWELL.text(), said(vega()));
        assertEquals(QuestStep.COMPLETE, step());
        assertEquals(StoryText.VEGA_CHAT.text(), said(vega()));
    }

    @Test
    void theGuideLeavesForLaterThoseWhoAreWaiting() {
        game.quests().goTo(QuestStep.MEET_ANIMALS);
        game.world().goToMap(WORLD);
        playerUseCase.moveTo(CollarUseCase.TUERCA.place().col() * TILE, CollarUseCase.TUERCA.place().row() * TILE);
        assertEquals(Optional.of(CollarUseCase.TUERCA.place()), game.guide().target());

        animal(CollarUseCase.TUERCA).speak();
        assertEquals(Optional.of(CollarUseCase.BIGOTES.place()), game.guide().target());

        bring(CollarUseCase.TUERCA);
        assertEquals(Optional.of(CollarUseCase.TUERCA.place()), game.guide().target());
    }

    @Test
    void theGuideShowsTheDoorOfThoseWhoLiveIndoors() {
        game.quests().goTo(QuestStep.MEET_ANIMALS);
        Stream.of(CollarUseCase.values()).filter(who -> who != CollarUseCase.BIT).forEach(this::help);
        game.world().goToMap(WORLD);
        assertEquals(Optional.of(StoryGuideUseCase.LABORATORY_DOOR), game.guide().target());

        game.world().goToMap(LABORATORY);
        assertEquals(Optional.of(CollarUseCase.BIT.place()), game.guide().target());
    }

    @Test
    void theWolfWithACollarStaysOutOfTheTown() {
        game.world().goToMap(WORLD);
        CollaredPetUseCase wolf = animal(CollarUseCase.COLMILLO);
        for (int i = 0; i < 20_000; i++) {
            wolf.update();
            assertFalse(RefugeUseCase.TOWN.keepsAway(WORLD, new GridPoint(wolf.worldX() / TILE, wolf.worldY() / TILE)));
        }
    }

    @Test
    void theFavoursAreSaved() {
        game.quests().goTo(QuestStep.MEET_ANIMALS);
        help(CollarUseCase.SIESTA);
        animal(CollarUseCase.MIGA).speak();
        SaveSection saved = new SaveSection();
        new ErrandSaveUseCase(game.errands()).writeTo(saved);
        game.errands().clear();
        new ErrandSaveUseCase(game.errands()).readFrom(saved);

        assertEquals(ErrandState.DONE, stateOf(CollarUseCase.SIESTA));
        assertEquals(ErrandState.ASKED, stateOf(CollarUseCase.MIGA));
        assertEquals(ErrandState.NOT_ASKED, stateOf(CollarUseCase.BIT));
    }

    @Test
    void aGameSavedWhenTheStoryEndedWithVegaAwakeGoesOn() {
        new QuestSaveUseCase(game.quests()).readFrom(
                new SaveSection().putString("step", "COMPLETE").putString("lastDone", "WAKE_VEGA"));

        assertEquals(QuestStep.INSTALL_TRANSLATOR, step());
    }
}
