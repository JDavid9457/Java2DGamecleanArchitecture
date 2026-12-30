package domain.usecase.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.pathfinding.FloodSearch;
import domain.model.pathfinding.GridPoint;
import domain.model.pathfinding.Ground;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.ports.StoragePorts;
import domain.model.text.GameText;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.input.InputDispatcherUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.FoodUseCase;
import domain.usecase.monster.MedicRobotUseCase;
import domain.usecase.monster.RobotKindUseCase;
import domain.usecase.monster.RobotUseCase;
import domain.usecase.villager.CookUseCase;

import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The restaurant, the hospital and the army base, on the real maps. */
class NewPlacesTest {

    private static final int TILE = 48;
    private static final int SIZE = 140;
    private static final int WORLD = GameMap.WORLD.ordinal();
    private static final GridPoint ROAD = new GridPoint(50, 66);

    private final FakePorts.Input input = new FakePorts.Input();
    private final FakePorts.Events events = new FakePorts.Events();
    private final UiStateUseCase ui = new UiStateUseCase();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(),
                    new StoragePorts(new ResourceMapLoader(), FakePorts.storage().saves(), FakePorts.storage()
                    .thumbnails()),
                    input, new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(),
                    new ResourceTextRepository())),
            ui, events);

    @BeforeEach
    void theRealMaps() {
        TileCatalog.definitions().forEach(tile -> game.tileMap().setSolid(tile.number(), tile.solid()));
        game.placeAllEntities();
    }

    private static GridPoint tileOf(EntityUseCase who) {
        var box = who.solidBoxInWorld();
        return new GridPoint((box.x() + box.width() / 2) / TILE, (box.y() + box.height() / 2) / TILE);
    }

    private boolean canWalkTo(GridPoint to) {
        boolean[][] solid = new boolean[SIZE][SIZE];
        for (int col = 0; col < SIZE; col++) {
            for (int row = 0; row < SIZE; row++) {
                solid[col][row] = game.tileMap().isSolid(WORLD, col, row);
            }
        }
        return !new FloodSearch(Ground.of(solid)).wayToNearest(ROAD, to::equals).isEmpty();
    }

    private List<RobotUseCase> robots(GameMap map, Predicate<GridPoint> where) {
        return Stream.of(game.world().monsters[map.ordinal()]).filter(RobotUseCase.class::isInstance)
                .map(RobotUseCase.class::cast)
                .filter(robot -> where.test(tileOf(robot))).toList();
    }

    @ParameterizedTest
    @CsvSource({ "restaurant,43,75", "armory,62,53", "hospital,35,42", "base,80,79", "helicopter,80,88", "rockets,74,86",
            "west fence,72,88" })
    void theyCanBeReachedOnFoot(String place, int col, int row) {
        assertTrue(canWalkTo(new GridPoint(col, row)), place);
    }

    @Test
    void nobodyStartsInsideAWall() {
        for (GameMap map : GameMap.values()) {
            Stream.of(game.world().monsters[map.ordinal()], game.world().npcs[map.ordinal()]).flatMap(Stream::of)
                    .filter(Objects::nonNull).filter(who -> !who.isObstacle()).map(NewPlacesTest::tileOf)
                    .forEach(tile -> assertFalse(game.tileMap().isSolid(map.ordinal(), tile.col(), tile.row()), map
                    + " " + tile));
        }
    }

    @Test
    void aroundTheHospitalAndInItThereAreOnlyMedics() {
        List<RobotUseCase> inside = robots(GameMap.HOSPITAL, tile -> true);
        List<RobotUseCase> around = robots(GameMap.WORLD,
                tile -> tile.col() >= 28 && tile.col() <= 43 && tile.row() >= 37 && tile.row() <= 48);

        assertEquals(3, inside.size());
        assertEquals(3, around.size());
        Stream.concat(inside.stream(), around.stream()).forEach(robot -> assertInstanceOf(MedicRobotUseCase.class,
                robot));
    }

    @Test
    void theBaseHasTheRobotsOfTheArmy() {
        List<RobotKindUseCase> kinds = robots(GameMap.WORLD, tile -> tile.col() >= 71 && tile.col() <= 89
                && tile.row() >= 77)
                .stream().map(RobotUseCase::kind).distinct().sorted().toList();

        assertEquals(List.of(RobotKindUseCase.WAR, RobotKindUseCase.MISSILE, RobotKindUseCase.ROCKET,
                RobotKindUseCase.SAPPER, RobotKindUseCase.DRONE), kinds);
    }

    @Test
    void theCookOfTheRestaurantSellsFood() {
        CookUseCase cook = Stream.of(game.world().npcs[GameMap.RESTAURANT.ordinal()])
                .filter(CookUseCase.class::isInstance)
                .map(CookUseCase.class::cast).findFirst().orElseThrow();

        assertTrue(cook.inventory().items().stream().filter(FoodUseCase.class::isInstance).count() >= 4);
        assertTrue(RefugeUseCase.ANY.shelters(GameMap.RESTAURANT.ordinal(), new GridPoint(5, 5)));
    }

    @Test
    void theCookDoesNotLeaveTheCounterAndEscapeLeavesTheTrade() {
        CookUseCase cook = Stream.of(game.world().npcs[GameMap.RESTAURANT.ordinal()])
                .filter(CookUseCase.class::isInstance).map(CookUseCase.class::cast)
                .findFirst().orElseThrow();
        GridPoint counter = tileOf(cook);
        for (int frame = 0; frame < 300; frame++) {
            cook.update();
        }
        assertEquals(counter, tileOf(cook));

        ui.merchant = cook;
        ui.changeState(GameState.TRADE);
        input.pressed.add(GameAction.MENU);
        new InputDispatcherUseCase(game).processPendingInput();
        assertEquals(GameState.PLAY, ui.state(), "no box is left open");
        assertEquals(GameText.COME_AGAIN.text(), cook.speech().line().orElseThrow(), "they say goodbye");
    }
}
