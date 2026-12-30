package domain.usecase.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.game.TileLocation;
import domain.model.pathfinding.GridPoint;
import domain.model.quest.QuestStep;
import domain.model.save.SaveSection;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.input.UiState;
import domain.usecase.item.SolarPanel;
import domain.usecase.monster.Zombie;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;
import domain.usecase.ports.StoragePorts;
import domain.usecase.save.QuestSave;
import domain.usecase.scene.Landmark;
import domain.usecase.scene.LandmarkKind;
import domain.usecase.text.StoryText;
import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** Before the data center the ground gives way: the hidden laboratory, and how to get out of it. */
class LabEscapeTest {

    private static final int TILE = 48;
    private static final int WORLD = GameMap.WORLD.ordinal();
    private static final int BELOW = GameMap.LEAK_LAB.ordinal();

    private final UiState ui = new UiState();
    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContext game = GameContext.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(),
                    new StoragePorts(new ResourceMapLoader(), FakePorts.storage().saves(), FakePorts.storage().thumbnails()),
                    new FakePorts.Input(), new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            ui, events);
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

    // Before the data center, with the panel
    private void at(QuestStep step, TileLocation place) {
        game.quests().goTo(step);
        player.inventory().add(new SolarPanel(events));
        moveTo(place);
    }

    private void moveTo(TileLocation place) {
        game.world().goToMap(place.map());
        player.moveTo(place.col() * TILE, place.row() * TILE);
        ui.changeState(GameState.PLAY);
    }

    private TileLocation place() {
        return new TileLocation(game.world().currentMap(), player.worldX() / TILE, player.worldY() / TILE);
    }

    // One frame of the story, and the change of place if there is one
    private void play() {
        new Story(game).update();
        for (int i = 0; i < 60 && ui.state() == GameState.TRANSITION; i++) {
            game.eventHandler().updateTransition();
        }
    }

    private void use(LandmarkKind kind) {
        Stream.of(game.world().npcs[BELOW]).filter(npc -> npc instanceof Landmark landmark && landmark.kind() == kind)
                .findFirst().orElseThrow().speak();
    }

    private long sinkholes() {
        return Stream.of(game.world().npcs[WORLD])
                .filter(npc -> npc instanceof Landmark landmark && landmark.kind() == LandmarkKind.SINKHOLE).count();
    }

    private long zombies() {
        return Stream.of(game.world().monsters[BELOW]).filter(Zombie.class::isInstance).count();
    }

    @Test
    void atTheDoorOfTheDataCenterTheGroundGivesWay() {
        at(QuestStep.REACH_VEGA, new TileLocation(WORLD, 39, 65));
        int life = player.life().current();
        play();
        assertEquals(LabEscape.LANDING, place());

        play();
        assertEquals(QuestStep.UNLOCK_LAB, step());
        assertEquals(life - 1, player.life().current());
        assertEquals(StoryText.LAB_LANDING.text(), events.dialogues.getLast());
        assertEquals(StoryText.objective(QuestStep.UNLOCK_LAB), game.guide().objective().orElseThrow());
    }

    @Test
    void theFallKillsNobody() {
        at(QuestStep.REACH_VEGA, LabEscape.LANDING);
        player.life().drain(player.life().current() - 1);
        play();

        assertEquals(1, player.life().current());
    }

    @Test
    void whoeverWasAlreadyInsideFallsBesideTheIntelligence() {
        at(QuestStep.REACH_VEGA, new TileLocation(GameMap.LABORATORY.ordinal(), 19, 7));
        play();

        assertEquals(LabEscape.LANDING, place());
    }

    @Test
    void fartherAwayTheGroundHolds() {
        TileLocation gate = new TileLocation(WORLD, 46, 69);
        at(QuestStep.REACH_VEGA, gate);
        play();

        assertEquals(gate, place());
        assertEquals(Optional.of(StoryGuide.LABORATORY_DOOR), game.guide().target());
    }

    @Test
    void withoutThePanelItHoldsToo() {
        at(QuestStep.REACH_VEGA, new TileLocation(WORLD, 39, 65));
        player.inventory().remove(player.inventory().get(0));
        play();

        assertEquals(WORLD, game.world().currentMap());
        assertEquals(Optional.of(StoryGuide.CAMP), game.guide().target());
    }

    @Test
    void theDoorIsLockedUntilTheConsoleIsUsed() {
        at(QuestStep.UNLOCK_LAB, LabEscape.LANDING);
        assertEquals(Optional.empty(), game.guide().target());
        use(LandmarkKind.LAB_DOOR);
        assertEquals(QuestStep.UNLOCK_LAB, step());

        long before = zombies();
        use(LandmarkKind.LAB_CONSOLE);

        assertEquals(QuestStep.LEAVE_LAB, step());
        assertEquals(before + LabEscape.LOCKED_IN.size(), zombies());
        assertEquals(StoryText.LAB_UNLOCKED.text(), events.dialogues.getLast());
        assertEquals(Optional.of(LabEscape.DOOR), game.guide().target());

        use(LandmarkKind.LAB_CONSOLE);
        assertEquals(QuestStep.LEAVE_LAB, step());
    }

    @Test
    void theWayOutComesUpInTheTownWithThePanel() {
        at(QuestStep.LEAVE_LAB, LabEscape.DOOR);
        use(LandmarkKind.LAB_DOOR);
        assertEquals(StoryText.LAB_DOOR_OPEN.text(), events.dialogues.getLast());
        play();
        play();

        assertEquals(LabEscape.MANHOLE, place());
        assertEquals(QuestStep.COMPLETE, step());
        assertTrue(new PanelRobbery(game).hasPanel());
        assertFalse(game.tileMap().isSolid(WORLD, LabEscape.MANHOLE.col(), LabEscape.MANHOLE.row()));
    }

    @Test
    void theHoleStaysAndThereIsOnlyOne() {
        at(QuestStep.COMPLETE, new TileLocation(WORLD, 39, 63));
        play();
        play();
        assertEquals(1, sinkholes());
        assertEquals(WORLD, game.world().currentMap());

        game.assetSetter().placeNpcs();
        play();
        assertEquals(1, sinkholes());
    }

    @Test
    void whoeverDiesDownThereWakesUpDownThere() {
        at(QuestStep.UNLOCK_LAB, new TileLocation(BELOW, 20, 11));
        game.retry();

        assertEquals(LabEscape.LANDING, place());
        play();
        assertEquals(QuestStep.UNLOCK_LAB, step());
    }

    @Test
    void afterwardsTheyWakeUpInTheRefugeAgain() {
        at(QuestStep.REACH_VEGA, new TileLocation(WORLD, 50, 50));
        game.retry();

        assertEquals(Story.BED, place());
    }

    // From the landing, by the walkable tiles
    @Test
    void everythingInTheLaboratoryCanBeReached() {
        game.world().goToMap(BELOW);
        GridPoint start = new GridPoint(LabEscape.LANDING.col(), LabEscape.LANDING.row());
        Stream<GridPoint> before = Stream.of(game.world().npcs[BELOW]).filter(Landmark.class::isInstance)
                .map(thing -> new GridPoint(thing.worldX() / TILE, thing.worldY() / TILE + 1));
        Stream.concat(before, LabEscape.LOCKED_IN.stream()).forEach(place ->
                assertFalse(game.pathFinder().wayToNearest(start, place::equals, any -> false).isEmpty(),
                        place + " cannot be reached"));
    }

    @Test
    void aGameSavedWhenTheStoryEndedWithTheThiefGoesOn() {
        new QuestSave(game.quests()).readFrom(
                new SaveSection().putString("step", "COMPLETE").putString("lastDone", "CATCH_THIEF"));

        assertEquals(QuestStep.REACH_VEGA, step());
    }
}
