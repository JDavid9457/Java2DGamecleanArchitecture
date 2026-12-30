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
import domain.model.geometry.Direction;
import domain.model.pathfinding.GridPoint;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.ports.StoragePorts;
import domain.model.quest.QuestStep;
import domain.model.save.SaveSection;
import domain.model.scene.LandmarkKind;
import domain.model.text.StoryText;
import domain.model.villager.Neighbour;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.SolarPanelUseCase;
import domain.usecase.monster.ZombieUseCase;
import domain.usecase.save.QuestSaveUseCase;
import domain.usecase.scene.LandmarkUseCase;
import domain.usecase.villager.VillagerUseCase;
import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** Before the data center the ground gives way: the hidden laboratory, and how to get out of it. */
class LabEscapeUseCaseTest {

    private static final int TILE = 48;
    private static final int WORLD = GameMap.WORLD.ordinal();
    private static final int BELOW = GameMap.LEAK_LAB.ordinal();

    private final UiStateUseCase ui = new UiStateUseCase();
    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(),
                    new StoragePorts(new ResourceMapLoader(), FakePorts.storage().saves(), FakePorts.storage()
                    .thumbnails()),
                    new FakePorts.Input(), new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(),
                    new ResourceTextRepository())),
            ui, events);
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

    // Before the data center, with the panel
    private void at(QuestStep step, TileLocation place) {
        game.quests().goTo(step);
        playerUseCase.inventory().add(new SolarPanelUseCase(events));
        moveTo(place);
    }

    private void moveTo(TileLocation place) {
        game.world().goToMap(place.map());
        playerUseCase.moveTo(place.col() * TILE, place.row() * TILE);
        ui.changeState(GameState.PLAY);
    }

    private TileLocation place() {
        return new TileLocation(game.world().currentMap(), playerUseCase.worldX() / TILE, playerUseCase
                .worldY() / TILE);
    }

    // One frame of the story, and the change of place if there is one
    private void play() {
        new StoryUseCase(game).update();
        for (int i = 0; i < 60 && ui.state() == GameState.TRANSITION; i++) {
            game.eventHandler().updateTransition();
        }
    }

    private void use(LandmarkKind kind) {
        Stream.of(game.world().npcs[BELOW]).filter(npc -> npc instanceof LandmarkUseCase landmarkUseCase
                && landmarkUseCase.kind() == kind)
                .findFirst().orElseThrow().speak();
    }

    private long sinkholes() {
        return Stream.of(game.world().npcs[WORLD])
                .filter(npc -> npc instanceof LandmarkUseCase landmarkUseCase
                && landmarkUseCase.kind() == LandmarkKind.SINKHOLE).count();
    }

    private long zombies() {
        return Stream.of(game.world().monsters[BELOW]).filter(ZombieUseCase.class::isInstance).count();
    }

    @Test
    void atTheDoorOfTheDataCenterTheGroundGivesWay() {
        at(QuestStep.REACH_VEGA, new TileLocation(WORLD, 39, 65));
        int life = playerUseCase.life().current();
        play();
        assertEquals(LabEscapeUseCase.LANDING, place());

        play();
        assertEquals(QuestStep.UNLOCK_LAB, step());
        assertEquals(life - 1, playerUseCase.life().current());
        assertEquals(StoryText.LAB_LANDING.text(), events.dialogues.getLast());
        assertEquals(StoryText.objective(QuestStep.UNLOCK_LAB), game.guide().objective().orElseThrow());
    }

    @Test
    void theFallKillsNobody() {
        at(QuestStep.REACH_VEGA, LabEscapeUseCase.LANDING);
        playerUseCase.life().drain(playerUseCase.life().current() - 1);
        play();

        assertEquals(1, playerUseCase.life().current());
    }

    @Test
    void whoeverWasAlreadyInsideFallsBesideTheIntelligence() {
        at(QuestStep.REACH_VEGA, new TileLocation(GameMap.LABORATORY.ordinal(), 19, 7));
        play();

        assertEquals(LabEscapeUseCase.LANDING, place());
    }

    @Test
    void fartherAwayTheGroundHolds() {
        TileLocation gate = new TileLocation(WORLD, 46, 69);
        at(QuestStep.REACH_VEGA, gate);
        play();

        assertEquals(gate, place());
        assertEquals(Optional.of(StoryGuideUseCase.LABORATORY_DOOR), game.guide().target());
    }

    @Test
    void withoutThePanelItHoldsToo() {
        at(QuestStep.REACH_VEGA, new TileLocation(WORLD, 39, 65));
        playerUseCase.inventory().remove(playerUseCase.inventory().get(0));
        play();

        assertEquals(WORLD, game.world().currentMap());
        assertEquals(Optional.of(StoryGuideUseCase.CAMP), game.guide().target());
    }

    @Test
    void theDoorIsLockedUntilTheConsoleIsUsed() {
        at(QuestStep.UNLOCK_LAB, LabEscapeUseCase.LANDING);
        assertEquals(Optional.empty(), game.guide().target());
        use(LandmarkKind.LAB_DOOR);
        assertEquals(QuestStep.UNLOCK_LAB, step());

        long before = zombies();
        use(LandmarkKind.LAB_CONSOLE);

        assertEquals(QuestStep.LEAVE_LAB, step());
        assertEquals(before + LabEscapeUseCase.LOCKED_IN.size(), zombies());
        assertEquals(StoryText.LAB_UNLOCKED.text(), events.dialogues.getLast());
        assertEquals(Optional.of(LabEscapeUseCase.DOOR), game.guide().target());

        use(LandmarkKind.LAB_CONSOLE);
        assertEquals(QuestStep.LEAVE_LAB, step());
    }

    @Test
    void theWayOutComesUpInTheTownWithThePanel() {
        at(QuestStep.LEAVE_LAB, LabEscapeUseCase.DOOR);
        use(LandmarkKind.LAB_DOOR);
        assertEquals(StoryText.LAB_DOOR_OPEN.text(), events.dialogues.getLast());
        play();
        play();

        assertEquals(LabEscapeUseCase.MANHOLE, place());
        assertEquals(QuestStep.CONNECT_PANEL, step());
        assertTrue(new PanelRobberyUseCase(game).hasPanel());
        assertFalse(game.tileMap().isSolid(WORLD, LabEscapeUseCase.MANHOLE.col(), LabEscapeUseCase.MANHOLE.row()));
    }

    @Test
    void whatTheDoorSaysIsReadBeforeGoingOut() {
        at(QuestStep.LEAVE_LAB, LabEscapeUseCase.DOOR);
        use(LandmarkKind.LAB_DOOR);
        ui.changeState(GameState.DIALOGUE);
        game.updateWorld();
        assertEquals(GameState.DIALOGUE, ui.state());

        ui.changeState(GameState.PLAY);
        game.updateWorld();
        assertEquals(GameState.TRANSITION, ui.state());
    }

    @Test
    void whoeverComesUpUnderSomebodyCanWalkAway() {
        at(QuestStep.CONNECT_PANEL, LabEscapeUseCase.MANHOLE);
        EntityUseCase lucia = new VillagerUseCase(game, Neighbour.LUCIA);
        lucia.moveTo(playerUseCase.worldX(), playerUseCase.worldY());

        for (Direction way : Direction.values()) {
            assertFalse(isInTheWay(lucia, way), "stuck going " + way);
        }

        lucia.moveTo(playerUseCase.worldX() + TILE / 2, playerUseCase.worldY());
        assertTrue(isInTheWay(lucia, Direction.RIGHT));
        assertFalse(isInTheWay(lucia, Direction.LEFT));
    }

    // For somebody who stands where the player is
    private boolean isInTheWay(EntityUseCase who, Direction way) {
        EntityUseCase walker = new VillagerUseCase(game, Neighbour.SARA);
        walker.moveTo(playerUseCase.worldX(), playerUseCase.worldY());
        walker.face(way);
        game.collisionChecker().checkEntity(walker, new EntityUseCase[][] { { who } });
        return walker.isBlocked();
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

        assertEquals(LabEscapeUseCase.LANDING, place());
        play();
        assertEquals(QuestStep.UNLOCK_LAB, step());
    }

    @Test
    void afterwardsTheyWakeUpInTheRefugeAgain() {
        at(QuestStep.REACH_VEGA, new TileLocation(WORLD, 50, 50));
        game.retry();

        assertEquals(StoryUseCase.BED, place());
    }

    // From the landing, by the walkable tiles
    @Test
    void everythingInTheLaboratoryCanBeReached() {
        game.world().goToMap(BELOW);
        GridPoint start = new GridPoint(LabEscapeUseCase.LANDING.col(), LabEscapeUseCase.LANDING.row());
        Stream<GridPoint> before = Stream.of(game.world().npcs[BELOW]).filter(LandmarkUseCase.class::isInstance)
                .map(thing -> new GridPoint(thing.worldX() / TILE, thing.worldY() / TILE + 1));
        Stream.concat(before, LabEscapeUseCase.LOCKED_IN.stream()).forEach(place ->
                assertFalse(game.pathFinder().wayToNearest(start, place::equals, any -> false).isEmpty(),
                        place + " cannot be reached"));
    }

    @Test
    void aGameSavedWhenTheStoryEndedWithTheThiefGoesOn() {
        new QuestSaveUseCase(game.quests()).readFrom(
                new SaveSection().putString("step", "COMPLETE").putString("lastDone", "CATCH_THIEF"));

        assertEquals(QuestStep.REACH_VEGA, step());
    }
}
