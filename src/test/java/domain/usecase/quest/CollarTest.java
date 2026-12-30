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
import domain.model.quest.QuestStep;
import domain.model.save.SaveSection;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import domain.usecase.input.UiState;
import domain.usecase.item.BluePotion;
import domain.usecase.item.Food;
import domain.usecase.item.ItemBag;
import domain.usecase.item.Mushroom;
import domain.usecase.machine.AiCore;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.ports.StoragePorts;
import domain.usecase.save.ErrandSave;
import domain.usecase.save.QuestSave;
import domain.usecase.text.GameText;
import domain.usecase.text.StoryText;
import domain.usecase.world.Refuge;
import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The nine animals with a collar: their favours, what they know, and the end of the first act. */
class CollarTest {

    private static final int TILE = 48;
    private static final int WORLD = GameMap.WORLD.ordinal();
    private static final int LABORATORY = GameMap.LABORATORY.ordinal();

    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContext game = GameContext.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(),
                    new StoragePorts(new ResourceMapLoader(), FakePorts.storage().saves(), FakePorts.storage().thumbnails()),
                    new FakePorts.Input(), new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiState(), events);
    private final Player player = game.player();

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

    private CollaredPet animal(Collar who) {
        return Stream.of(game.world().npcs[who.place().map()]).filter(CollaredPet.class::isInstance)
                .map(CollaredPet.class::cast).filter(pet -> pet.name().equals(who.title().text())).findFirst().orElseThrow();
    }

    private String said(Entity who) {
        who.speak();
        return events.dialogues.getLast();
    }

    private Entity vega() {
        return Stream.of(game.world().npcs[LABORATORY]).filter(AiCore.class::isInstance).findFirst().orElseThrow();
    }

    private ErrandState stateOf(Collar who) {
        return game.errands().state(who.errand());
    }

    private void bring(Collar who) {
        switch (who) {
            case BIT -> player.pouch().add(Ammo.BATTERY, 3);
            case MIGA -> ItemBag.store(player.inventory(), new Food(events, Meal.EGG));
            case SARDINA -> player.pouch().add(Ammo.BOTTLE, 1);
            case PEPITA -> player.pouch().add(Ammo.STONE, 5);
            case TUERCA -> ItemBag.store(player.inventory(), new Food(events, Meal.MEAT));
            case COLMILLO -> ItemBag.store(player.inventory(), new Mushroom(events));
            case SIESTA, BIGOTES, DUNA -> { /* They want nothing */ }
        }
    }

    private void help(Collar who) {
        animal(who).speak();
        if (stateOf(who) == ErrandState.ASKED) {
            bring(who);
            animal(who).speak();
        }
    }

    @ParameterizedTest
    @EnumSource(Collar.class)
    void everyAnimalIsWhereTheGuideSays(Collar who) {
        CollaredPet pet = animal(who);

        assertEquals(who.place(), new TileLocation(who.place().map(), pet.worldX() / TILE, pet.worldY() / TILE));
        assertFalse(game.tileMap().isSolid(who.place().map(), who.place().col(), who.place().row()));
    }

    @ParameterizedTest
    @EnumSource(Collar.class)
    void withoutTheTranslatorTheyOnlyMakeTheirNoise(Collar who) {
        game.quests().goTo(QuestStep.INSTALL_TRANSLATOR);
        int windows = events.dialogues.size();
        animal(who).speak();

        assertEquals(windows, events.dialogues.size());
        assertEquals(who.kind().noise().text(), animal(who).speech().line().orElseThrow());
        assertEquals(ErrandState.NOT_ASKED, stateOf(who));
    }

    @ParameterizedTest
    @EnumSource(Collar.class)
    void everyFavourIsDoneOnceAndThenTheyRepeatWhatTheyKnow(Collar who) {
        game.quests().goTo(QuestStep.MEET_ANIMALS);
        int exp = player.growth().progress().experience().exp();
        help(who);

        assertEquals(ErrandState.DONE, stateOf(who));
        assertEquals(exp + CollarErrand.EXP, player.growth().progress().experience().exp());
        assertTrue(events.dialogues.getLast().contains(who.hint()));
        assertEquals(who.hint(), said(animal(who)));
        assertEquals(exp + CollarErrand.EXP, player.growth().progress().experience().exp());
    }

    @Test
    void whatTheyWantIsTakenAndTheirGiftIsGiven() {
        game.quests().goTo(QuestStep.MEET_ANIMALS);
        assertEquals(Collar.BIT.asks(), said(animal(Collar.BIT)));
        assertEquals(Collar.BIT.asks(), said(animal(Collar.BIT)));
        player.pouch().add(Ammo.BATTERY, 4);

        assertTrue(said(animal(Collar.BIT)).startsWith(StoryText.BIT_THANKS.text()));

        assertEquals(1, player.pouch().count(Ammo.BATTERY));
        assertTrue(player.inventory().items().stream().anyMatch(BluePotion.class::isInstance));
    }

    @Test
    void goingUpALevelIsReadToo() {
        game.quests().goTo(QuestStep.MEET_ANIMALS);
        player.growth().gainExp(player.growth().progress().experience().nextLevelExp() - player.growth().progress().experience().exp() - 1);
        int level = player.growth().progress().experience().level();

        String words = said(animal(Collar.DUNA));

        assertEquals(level + 1, player.growth().progress().experience().level());
        assertTrue(words.endsWith(GameText.LEVEL_UP.formatted(level + 1)));
    }

    @Test
    void fromTheTranslatorToTheEndOfTheAct() {
        game.quests().goTo(QuestStep.INSTALL_TRANSLATOR);
        assertEquals(StoryText.VEGA_TRANSLATOR.text(), said(vega()));
        assertEquals(StoryText.VEGA_COLLARS.text(), said(vega()));
        assertTrue(game.guide().objective().orElseThrow().endsWith("0/9"));

        for (Collar who : Collar.values()) {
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
        player.moveTo(Collar.TUERCA.place().col() * TILE, Collar.TUERCA.place().row() * TILE);
        assertEquals(Optional.of(Collar.TUERCA.place()), game.guide().target());

        animal(Collar.TUERCA).speak();
        assertEquals(Optional.of(Collar.BIGOTES.place()), game.guide().target());

        bring(Collar.TUERCA);
        assertEquals(Optional.of(Collar.TUERCA.place()), game.guide().target());
    }

    @Test
    void theGuideShowsTheDoorOfThoseWhoLiveIndoors() {
        game.quests().goTo(QuestStep.MEET_ANIMALS);
        Stream.of(Collar.values()).filter(who -> who != Collar.BIT).forEach(this::help);
        game.world().goToMap(WORLD);
        assertEquals(Optional.of(StoryGuide.LABORATORY_DOOR), game.guide().target());

        game.world().goToMap(LABORATORY);
        assertEquals(Optional.of(Collar.BIT.place()), game.guide().target());
    }

    @Test
    void theWolfWithACollarStaysOutOfTheTown() {
        game.world().goToMap(WORLD);
        CollaredPet wolf = animal(Collar.COLMILLO);
        for (int i = 0; i < 20_000; i++) {
            wolf.update();
            assertFalse(Refuge.TOWN.keepsAway(WORLD, new GridPoint(wolf.worldX() / TILE, wolf.worldY() / TILE)));
        }
    }

    @Test
    void theFavoursAreSaved() {
        game.quests().goTo(QuestStep.MEET_ANIMALS);
        help(Collar.SIESTA);
        animal(Collar.MIGA).speak();
        SaveSection saved = new SaveSection();
        new ErrandSave(game.errands()).writeTo(saved);
        game.errands().clear();
        new ErrandSave(game.errands()).readFrom(saved);

        assertEquals(ErrandState.DONE, stateOf(Collar.SIESTA));
        assertEquals(ErrandState.ASKED, stateOf(Collar.MIGA));
        assertEquals(ErrandState.NOT_ASKED, stateOf(Collar.BIT));
    }

    @Test
    void aGameSavedWhenTheStoryEndedWithVegaAwakeGoesOn() {
        new QuestSave(game.quests()).readFrom(
                new SaveSection().putString("step", "COMPLETE").putString("lastDone", "WAKE_VEGA"));

        assertEquals(QuestStep.INSTALL_TRANSLATOR, step());
    }
}
