package domain.usecase.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.model.hack.HackOrder;
import domain.model.vehicle.CarPart;
import domain.model.vehicle.TruckState;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.input.UiState;
import domain.usecase.item.TruckPart;
import domain.usecase.monster.GuardBrain;
import domain.usecase.monster.Robot;
import domain.usecase.monster.Zombie;
import domain.usecase.ports.GamePorts;
import domain.usecase.ports.SettingsPorts;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The old truck: looking for its parts, repairing it alone or with a robot, and driving it. */
class TruckTest {

    private static final int TILE = 48;
    private static final int COL = 58;
    private static final int ROW = 59;

    private final FakePorts.Input input = new FakePorts.Input();
    private final GameContext game = GameContext.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiState(), new FakePorts.Events());
    private final Player player = game.player();
    private final Truck truck = new Truck(game);

    @BeforeEach
    void onlyTheTruck() {
        Stream.of(game.world().objects).forEach(objects -> Arrays.fill(objects, null));
        Stream.of(game.world().npcs).forEach(npcs -> Arrays.fill(npcs, null));
        Stream.of(game.world().monsters).forEach(monsters -> Arrays.fill(monsters, null));
        truck.moveTo(COL * TILE, ROW * TILE);
        game.world().npcsHere()[0] = truck;
        player.moveTo((COL - 1) * TILE, (ROW + 1) * TILE);
        player.face(Direction.RIGHT);
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            player.update();
            game.world().update();
        }
    }

    private void give(CarPart part) {
        player.inventory().add(new TruckPart(game.events(), part));
    }

    private void fix() {
        Stream.of(CarPart.values())
                .forEach(part -> IntStream.range(0, part.needed()).forEach(i -> game.truck().fit(part)));
    }

    private Robot helper() {
        Robot robot = new Robot(game);
        robot.moveTo((COL - 2) * TILE, (ROW + 2) * TILE);
        robot.takeOver();
        game.world().monstersHere()[0] = robot;
        return robot;
    }

    // The only part lying about, at that distance from the truck
    private TruckPart onlyAnEngineAt(int cols, int rows) {
        frames(1);
        Arrays.fill(game.world().objectsHere(), null);
        TruckPart engine = new TruckPart(game.events(), CarPart.ENGINE);
        engine.moveTo((COL + cols) * TILE, (ROW + rows) * TILE);
        game.world().addObject(0, engine);
        return engine;
    }

    private long partsAbout() {
        return Stream.of(game.world().objectsHere()).filter(TruckPart.class::isInstance).count();
    }

    @Test
    void itsPartsAreScatteredOnGroundThatCanBeWalked() {
        frames(1);

        assertEquals(4, partsAbout());
        new SpareParts(game).onTheFloor().forEach(part -> assertFalse(
                game.tileMap().isSolid(0, part.worldX() / TILE, part.worldY() / TILE), part.name()));
    }

    @Test
    void theyAreNotScatteredTwice() {
        give(CarPart.ENGINE);

        new SpareParts(game).scatter();
        new SpareParts(game).scatter();

        assertEquals(3, partsAbout());
    }

    @Test
    void fittingAPartTakesAWhile() {
        give(CarPart.ENGINE);
        truck.speak();
        int x = player.worldX();

        frames(Truck.WORK_FRAMES - 1);
        assertTrue(player.work().isActive());
        assertEquals(0, game.truck().fitted(CarPart.ENGINE));
        assertEquals(x, player.worldX());
        frames(1);

        assertEquals(1, game.truck().fitted(CarPart.ENGINE));
        assertTrue(player.inventory().items().stream().noneMatch(TruckPart.class::isInstance));
    }

    @Test
    void withARobotNearbyItTakesHalfAsLong() {
        helper();
        give(CarPart.FUEL);
        truck.speak();

        frames(Truck.WORK_FRAMES / 2);

        assertEquals(1, game.truck().fitted(CarPart.FUEL));
    }

    @Test
    void withNoPartsItIsNotRepaired() {
        truck.speak();

        assertFalse(player.work().isActive());
        assertFalse(player.isDriving());
    }

    @Test
    void aRobotBringsAPartAndFitsIt() {
        Robot robot = helper();
        IntStream.range(0, 2).forEach(i -> game.truck().fit(CarPart.WHEEL));
        game.truck().fit(CarPart.FUEL);
        onlyAnEngineAt(1, 5);

        robot.obey(HackOrder.WORK);
        boolean carried = false;
        for (int i = 0; i < 3000 && !game.truck().isFixed(); i++) {
            game.world().update();
            carried |= robot.carried().isPresent();
        }

        assertTrue(carried);
        assertTrue(game.truck().isFixed());
        frames(2);
        assertInstanceOf(GuardBrain.class, robot.brain());
    }

    @Test
    void aRobotGoesRoundTheTruckToReachAPart() {
        Robot robot = helper();
        robot.moveTo((COL - 2) * TILE, (ROW + 1) * TILE);
        player.moveTo((COL - 8) * TILE, ROW * TILE);
        onlyAnEngineAt(4, 1);

        robot.obey(HackOrder.WORK);
        for (int i = 0; i < 2000 && robot.carried().isEmpty(); i++) {
            game.world().update();
        }

        assertTrue(robot.carried().isPresent());
    }

    @Test
    void aRobotGivenAnotherOrderLeavesThePartOnTheFloor() {
        Robot robot = helper();
        TruckPart engine = onlyAnEngineAt(-2, 6);
        robot.obey(HackOrder.WORK);
        for (int i = 0; i < 2000 && robot.carried().isEmpty(); i++) {
            game.world().update();
        }
        assertTrue(robot.carried().isPresent());

        robot.obey(HackOrder.PROTECT);

        assertTrue(robot.carried().isEmpty());
        assertTrue(Arrays.asList(game.world().objectsHere()).contains(engine));
    }

    @Test
    void repairedItCanBeDrivenAndGotOutOf() {
        fix();
        truck.speak();
        assertTrue(player.isDriving());

        frames(10);
        player.pressEnter();
        frames(1);

        assertFalse(player.isDriving());
        assertFalse(player.solidBoxInWorld().intersects(truck.solidBoxInWorld()));
        assertTrue(game.truck().parking().isPresent());
    }

    // Pixels it moves in that many frames with the key held
    private int driven(int count, GameAction key) {
        input.held.clear();
        if (key != null) {
            input.held.add(key);
        }
        int x = truck.worldX();
        int y = truck.worldY();
        frames(count);
        return Math.abs(truck.worldX() - x) + Math.abs(truck.worldY() - y);
    }

    @Test
    void itPicksUpSpeedAndRollsOnWhenTheKeysAreLetGo() {
        fix();
        truck.speak();
        int first = driven(1, GameAction.RIGHT);
        driven(40, GameAction.RIGHT);

        assertTrue(first > 0 && first < 8, "it starts at " + first);
        assertEquals(8, driven(1, GameAction.RIGHT));
        assertTrue(driven(5, null) > 0, "it rolls on");
        driven(40, null);
        assertEquals(0, driven(5, null));
    }

    @Test
    void onABendItIsSeenTurning() {
        fix();
        truck.speak();
        driven(20, GameAction.RIGHT);

        driven(1, GameAction.DOWN);
        assertTrue(truck.walkFrame().name().endsWith("down_right"), truck.walkFrame().name());
        driven(10, GameAction.DOWN);
        assertTrue(truck.walkFrame().name().contains("driven_down_"), truck.walkFrame().name());
    }

    @Test
    void atTheWheelNobodyReachesThePlayer() {
        fix();
        truck.speak();
        int life = player.life().current();

        player.combat().takeHit(new Zombie(game));

        assertEquals(life, player.life().current());
    }

    @Test
    void aGameSavedAtTheWheelGoesOnAtTheWheel() {
        fix();
        game.truck().park(new TruckState.Parking(COL * TILE, ROW * TILE, Direction.RIGHT));
        player.moveTo(COL * TILE + 24, ROW * TILE + 40);

        frames(1);

        assertTrue(player.isDriving());
    }
}
