package domain.usecase.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GridSize;
import domain.model.pathfinding.GridPoint;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.ports.StoragePorts;
import domain.model.quest.QuestStep;
import domain.model.save.SaveSection;
import domain.model.scene.LandmarkKind;
import domain.model.text.GameText;
import domain.model.text.StoryText;
import domain.model.villager.Neighbour;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.SolarPanelUseCase;
import domain.usecase.machine.AiCoreUseCase;
import domain.usecase.save.QuestSaveUseCase;
import domain.usecase.scene.LandmarkUseCase;
import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** One panel, a coffee machine that eats its power, and an intelligence that wakes up in a bad mood. */
class VegaStartUseCaseTest {

    private static final int TILE = 48;
    private static final int WORLD = GameMap.WORLD.ordinal();
    private static final int INSIDE = GameMap.LABORATORY.ordinal();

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

    private EntityUseCase thing(int map, Predicate<EntityUseCase> which) {
        return Stream.of(game.world().npcs[map]).filter(Objects::nonNull).filter(which).findFirst().orElseThrow();
    }

    private EntityUseCase landmark(int map, LandmarkKind kind) {
        return thing(map, npc -> npc instanceof LandmarkUseCase landmarkUseCase && landmarkUseCase.kind() == kind);
    }

    private EntityUseCase rack() {
        return landmark(WORLD, LandmarkKind.PANEL_RACK);
    }

    private EntityUseCase coffeeMachine() {
        return landmark(INSIDE, LandmarkKind.COFFEE_MACHINE);
    }

    private EntityUseCase vega() {
        return thing(INSIDE, AiCoreUseCase.class::isInstance);
    }

    private String said(EntityUseCase who) {
        who.speak();
        return events.dialogues.getLast();
    }

    private void givePanel() {
        playerUseCase.inventory().add(new SolarPanelUseCase(events));
    }

    private boolean hasPanel() {
        return new PanelRobberyUseCase(game).hasPanel();
    }

    private static String pictureOf(EntityUseCase thing) {
        thing.setAction();
        return thing.walkSprites().all().iterator().next().name();
    }

    @Test
    void thePanelGoesIntoTheRack() {
        game.quests().goTo(QuestStep.CONNECT_PANEL);
        givePanel();
        assertEquals(Optional.of(VegaStartUseCase.RACK), game.guide().target());
        assertEquals("objects/panel_rack", pictureOf(rack()));

        assertEquals(StoryText.PANEL_CONNECTED.text(), said(rack()));

        assertEquals(QuestStep.CHECK_VEGA, step());
        assertFalse(hasPanel());
        assertEquals("objects/panel_rack_after", pictureOf(rack()));
        assertEquals(StoryText.PANEL_RACK_ONE.text(), said(rack()));
        assertEquals(QuestStep.CHECK_VEGA, step());
    }

    @Test
    void withoutAPanelTheRackStaysEmptyAndTheCampHasMore() {
        game.quests().goTo(QuestStep.CONNECT_PANEL);

        assertEquals(StoryText.PANEL_RACK_DIALOGUES.lines().getFirst(), said(rack()));

        assertEquals(QuestStep.CONNECT_PANEL, step());
        assertEquals(Optional.of(StoryGuideUseCase.CAMP), game.guide().target());
        assertEquals(StoryText.objective(QuestStep.TAKE_PANEL), game.guide().objective().orElseThrow());
    }

    @Test
    void beforeItsTimeTheRackTakesNoPanel() {
        game.quests().goTo(QuestStep.CARRY_PANEL);
        givePanel();
        rack().speak();

        assertTrue(hasPanel());
        assertEquals(QuestStep.CARRY_PANEL, step());
    }

    @Test
    void theCoffeeMachineEatsThePowerUntilItIsUnplugged() {
        game.quests().goTo(QuestStep.CHECK_VEGA);
        coffeeMachine().speak();
        assertEquals(QuestStep.CHECK_VEGA, step());

        assertEquals(StoryText.VEGA_NO_POWER.text(), said(vega()));
        assertEquals(StoryText.VEGA_STILL_NO_POWER.text(), said(vega()));
        assertEquals(QuestStep.UNPLUG_COFFEE, step());

        assertEquals(StoryText.COFFEE_UNPLUGGED.text(), said(coffeeMachine()));
        assertEquals(StoryText.COFFEE_MACHINE_OFF.text(), said(coffeeMachine()));
        assertEquals("lab/coffee_machine_after", pictureOf(coffeeMachine()));
        assertEquals(QuestStep.WAKE_VEGA, step());
    }

    @Test
    void vegaWakesUpAndEverybodyNotices() {
        game.quests().goTo(QuestStep.WAKE_VEGA);
        assertEquals("lab/ai_core_1", pictureOf(vega()));

        assertEquals(StoryText.VEGA_WAKES.text(), said(vega()));

        assertEquals(QuestStep.INSTALL_TRANSLATOR, step());
        assertEquals("lab/ai_core_awake_1", pictureOf(vega()));
        assertEquals(StoryText.TOMAS_VEGA_AWAKE.text(),
                said(thing(INSIDE, npc -> npc.name().equals(Neighbour.TOMAS.displayName().text()))));
        assertEquals(Optional.of(StoryText.ROGELIO_VEGA_AWAKE.text()), new RogelioErrandUseCase(game).talk());
    }

    @Test
    void theGuideLeadsToTheDoorAndThenInside() {
        game.quests().goTo(QuestStep.UNPLUG_COFFEE);
        assertEquals(Optional.of(StoryGuideUseCase.LABORATORY_DOOR), game.guide().target());

        game.world().goToMap(INSIDE);
        assertEquals(Optional.of(VegaStartUseCase.COFFEE_MACHINE), game.guide().target());

        game.quests().goTo(QuestStep.WAKE_VEGA);
        assertEquals(Optional.of(VegaStartUseCase.CORE), game.guide().target());
    }

    @Test
    void inAGameWithoutStoryVegaSleepsOn() {
        game.quests().clear();

        assertEquals(GameText.VEGA_SCREEN.lines().getFirst(), said(vega()));
        assertEquals("lab/ai_core_1", pictureOf(vega()));
        assertEquals("objects/panel_rack", pictureOf(rack()));
    }

    @Test
    void theRackAndTheCoffeeMachineCanBeReached() {
        assertReachable(WORLD, new GridPoint(StoryGuideUseCase.LABORATORY_DOOR.col(),
                StoryGuideUseCase.LABORATORY_DOOR.row() + 1),
                new GridPoint(VegaStartUseCase.RACK.col(), VegaStartUseCase.RACK.row()));
        assertReachable(INSIDE, new GridPoint(11, 13),
                new GridPoint(VegaStartUseCase.COFFEE_MACHINE.col(), VegaStartUseCase.COFFEE_MACHINE.row() + 1));
    }

    private void assertReachable(int map, GridPoint from, GridPoint to) {
        game.world().goToMap(map);
        assertFalse(game.pathFinder().wayToNearest(from, to::equals, any -> false).isEmpty(), to
                + " cannot be reached");
    }

    @Test
    void aGameSavedWhenTheStoryEndedInTheLaboratoryGoesOn() {
        new QuestSaveUseCase(game.quests()).readFrom(
                new SaveSection().putString("step", "COMPLETE").putString("lastDone", "LEAVE_LAB"));

        assertEquals(QuestStep.CONNECT_PANEL, step());
    }
}
