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
import domain.model.quest.QuestStep;
import domain.model.save.SaveSection;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import domain.usecase.input.UiState;
import domain.usecase.item.SolarPanel;
import domain.usecase.machine.AiCore;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.ports.StoragePorts;
import domain.usecase.save.QuestSave;
import domain.usecase.scene.Landmark;
import domain.usecase.scene.LandmarkKind;
import domain.usecase.text.GameText;
import domain.usecase.text.StoryText;
import domain.usecase.villager.Neighbour;
import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** One panel, a coffee machine that eats its power, and an intelligence that wakes up in a bad mood. */
class VegaStartTest {

    private static final int TILE = 48;
    private static final int WORLD = GameMap.WORLD.ordinal();
    private static final int INSIDE = GameMap.LABORATORY.ordinal();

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

    private Entity thing(int map, Predicate<Entity> which) {
        return Stream.of(game.world().npcs[map]).filter(Objects::nonNull).filter(which).findFirst().orElseThrow();
    }

    private Entity landmark(int map, LandmarkKind kind) {
        return thing(map, npc -> npc instanceof Landmark landmark && landmark.kind() == kind);
    }

    private Entity rack() {
        return landmark(WORLD, LandmarkKind.PANEL_RACK);
    }

    private Entity coffeeMachine() {
        return landmark(INSIDE, LandmarkKind.COFFEE_MACHINE);
    }

    private Entity vega() {
        return thing(INSIDE, AiCore.class::isInstance);
    }

    private String said(Entity who) {
        who.speak();
        return events.dialogues.getLast();
    }

    private void givePanel() {
        player.inventory().add(new SolarPanel(events));
    }

    private boolean hasPanel() {
        return new PanelRobbery(game).hasPanel();
    }

    private static String pictureOf(Entity thing) {
        thing.setAction();
        return thing.walkSprites().all().iterator().next().name();
    }

    @Test
    void thePanelGoesIntoTheRack() {
        game.quests().goTo(QuestStep.CONNECT_PANEL);
        givePanel();
        assertEquals(Optional.of(VegaStart.RACK), game.guide().target());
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
        assertEquals(Optional.of(StoryGuide.CAMP), game.guide().target());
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

        assertEquals(QuestStep.COMPLETE, step());
        assertEquals("lab/ai_core_awake_1", pictureOf(vega()));
        assertEquals(StoryText.VEGA_CHAT.text(), said(vega()));
        assertEquals(StoryText.TOMAS_VEGA_AWAKE.text(),
                said(thing(INSIDE, npc -> npc.name().equals(Neighbour.TOMAS.displayName().text()))));
        assertEquals(Optional.of(StoryText.ROGELIO_VEGA_AWAKE.text()), new RogelioErrand(game).talk());
    }

    @Test
    void theGuideLeadsToTheDoorAndThenInside() {
        game.quests().goTo(QuestStep.UNPLUG_COFFEE);
        assertEquals(Optional.of(StoryGuide.LABORATORY_DOOR), game.guide().target());

        game.world().goToMap(INSIDE);
        assertEquals(Optional.of(VegaStart.COFFEE_MACHINE), game.guide().target());

        game.quests().goTo(QuestStep.WAKE_VEGA);
        assertEquals(Optional.of(VegaStart.CORE), game.guide().target());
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
        assertReachable(WORLD, new GridPoint(StoryGuide.LABORATORY_DOOR.col(), StoryGuide.LABORATORY_DOOR.row() + 1),
                new GridPoint(VegaStart.RACK.col(), VegaStart.RACK.row()));
        assertReachable(INSIDE, new GridPoint(11, 13),
                new GridPoint(VegaStart.COFFEE_MACHINE.col(), VegaStart.COFFEE_MACHINE.row() + 1));
    }

    private void assertReachable(int map, GridPoint from, GridPoint to) {
        game.world().goToMap(map);
        assertFalse(game.pathFinder().wayToNearest(from, to::equals, any -> false).isEmpty(), to + " cannot be reached");
    }

    @Test
    void aGameSavedWhenTheStoryEndedInTheLaboratoryGoesOn() {
        new QuestSave(game.quests()).readFrom(
                new SaveSection().putString("step", "COMPLETE").putString("lastDone", "LEAVE_LAB"));

        assertEquals(QuestStep.CONNECT_PANEL, step());
    }
}
