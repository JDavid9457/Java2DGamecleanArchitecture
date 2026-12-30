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
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.vehicle.CarPart;
import domain.model.vehicle.TruckState;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.item.TruckPartUseCase;
import domain.usecase.monster.GuardBrainUseCase;
import domain.usecase.monster.RobotUseCase;
import domain.usecase.monster.ZombieUseCase;

import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The old truck: looking for its parts, repairing it alone or with a robot, and driving it. */
class TruckUseCaseTest {

    private static final int TILE = 48;
    private static final int COL = 58;
    private static final int ROW = 59;

    private final FakePorts.Input input = new FakePorts.Input();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), FakePorts.storage(), input,
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(), new ResourceTextRepository())),
            new UiStateUseCase(), new FakePorts.Events());
    private final PlayerUseCase playerUseCase = game.player();
    private final TruckUseCase truckUseCase = new TruckUseCase(game);

    @BeforeEach
    void onlyTheTruck() {
        Stream.of(game.world().objects).forEach(objects -> Arrays.fill(objects, null));
        Stream.of(game.world().npcs).forEach(npcs -> Arrays.fill(npcs, null));
        Stream.of(game.world().monsters).forEach(monsters -> Arrays.fill(monsters, null));
        truckUseCase.moveTo(COL * TILE, ROW * TILE);
        game.world().npcsHere()[0] = truckUseCase;
        playerUseCase.moveTo((COL - 1) * TILE, (ROW + 1) * TILE);
        playerUseCase.face(Direction.RIGHT);
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            playerUseCase.update();
            game.world().update();
        }
    }

    private void give(CarPart part) {
        playerUseCase.inventory().add(new TruckPartUseCase(game.events(), part));
    }

    private void fix() {
        Stream.of(CarPart.values())
                .forEach(part -> IntStream.range(0, part.needed()).forEach(i -> game.truck().fit(part)));
    }

    private RobotUseCase helper() {
        RobotUseCase robotUseCase = new RobotUseCase(game);
        robotUseCase.moveTo((COL - 2) * TILE, (ROW + 2) * TILE);
        robotUseCase.takeOver();
        game.world().monstersHere()[0] = robotUseCase;
        return robotUseCase;
    }

    // The only part lying about, at that distance from the truck
    private TruckPartUseCase onlyAnEngineAt(int cols, int rows) {
        frames(1);
        Arrays.fill(game.world().objectsHere(), null);
        TruckPartUseCase engine = new TruckPartUseCase(game.events(), CarPart.ENGINE);
        engine.moveTo((COL + cols) * TILE, (ROW + rows) * TILE);
        game.world().addObject(0, engine);
        return engine;
    }

    private long partsAbout() {
        return Stream.of(game.world().objectsHere()).filter(TruckPartUseCase.class::isInstance).count();
    }

    @Test
    void itsPartsAreScatteredOnGroundThatCanBeWalked() {
        frames(1);

        assertEquals(4, partsAbout());
        new SparePartsUseCase(game).onTheFloor().forEach(part -> assertFalse(
                game.tileMap().isSolid(0, part.worldX() / TILE, part.worldY() / TILE), part.name()));
    }

    @Test
    void theyAreNotScatteredTwice() {
        give(CarPart.ENGINE);

        new SparePartsUseCase(game).scatter();
        new SparePartsUseCase(game).scatter();

        assertEquals(3, partsAbout());
    }

    @Test
    void fittingAPartTakesAWhile() {
        give(CarPart.ENGINE);
        truckUseCase.speak();
        int x = playerUseCase.worldX();

        frames(TruckUseCase.WORK_FRAMES - 1);
        assertTrue(playerUseCase.work().isActive());
        assertEquals(0, game.truck().fitted(CarPart.ENGINE));
        assertEquals(x, playerUseCase.worldX());
        frames(1);

        assertEquals(1, game.truck().fitted(CarPart.ENGINE));
        assertTrue(playerUseCase.inventory().items().stream().noneMatch(TruckPartUseCase.class::isInstance));
    }

    @Test
    void withARobotNearbyItTakesHalfAsLong() {
        helper();
        give(CarPart.FUEL);
        truckUseCase.speak();

        frames(TruckUseCase.WORK_FRAMES / 2);

        assertEquals(1, game.truck().fitted(CarPart.FUEL));
    }

    @Test
    void withNoPartsItIsNotRepaired() {
        truckUseCase.speak();

        assertFalse(playerUseCase.work().isActive());
        assertFalse(playerUseCase.isDriving());
    }

    @Test
    void aRobotBringsAPartAndFitsIt() {
        RobotUseCase robotUseCase = helper();
        IntStream.range(0, 2).forEach(i -> game.truck().fit(CarPart.WHEEL));
        game.truck().fit(CarPart.FUEL);
        onlyAnEngineAt(1, 5);

        robotUseCase.obey(HackOrder.WORK);
        boolean carried = false;
        for (int i = 0; i < 3000 && !game.truck().isFixed(); i++) {
            game.world().update();
            carried |= robotUseCase.carried().isPresent();
        }

        assertTrue(carried);
        assertTrue(game.truck().isFixed());
        frames(2);
        assertInstanceOf(GuardBrainUseCase.class, robotUseCase.brain());
    }

    @Test
    void aRobotGoesRoundTheTruckToReachAPart() {
        RobotUseCase robotUseCase = helper();
        robotUseCase.moveTo((COL - 2) * TILE, (ROW + 1) * TILE);
        playerUseCase.moveTo((COL - 8) * TILE, ROW * TILE);
        onlyAnEngineAt(4, 1);

        robotUseCase.obey(HackOrder.WORK);
        for (int i = 0; i < 2000 && robotUseCase.carried().isEmpty(); i++) {
            game.world().update();
        }

        assertTrue(robotUseCase.carried().isPresent());
    }

    @Test
    void aRobotGivenAnotherOrderLeavesThePartOnTheFloor() {
        RobotUseCase robotUseCase = helper();
        TruckPartUseCase engine = onlyAnEngineAt(-2, 6);
        robotUseCase.obey(HackOrder.WORK);
        for (int i = 0; i < 2000 && robotUseCase.carried().isEmpty(); i++) {
            game.world().update();
        }
        assertTrue(robotUseCase.carried().isPresent());

        robotUseCase.obey(HackOrder.PROTECT);

        assertTrue(robotUseCase.carried().isEmpty());
        assertTrue(Arrays.asList(game.world().objectsHere()).contains(engine));
    }

    @Test
    void repairedItCanBeDrivenAndGotOutOf() {
        fix();
        truckUseCase.speak();
        assertTrue(playerUseCase.isDriving());

        frames(10);
        playerUseCase.pressEnter();
        frames(1);

        assertFalse(playerUseCase.isDriving());
        assertFalse(playerUseCase.solidBoxInWorld().intersects(truckUseCase.solidBoxInWorld()));
        assertTrue(game.truck().parking().isPresent());
    }

    // Pixels it moves in that many frames with the key held
    private int driven(int count, GameAction key) {
        input.held.clear();
        if (key != null) {
            input.held.add(key);
        }
        int x = truckUseCase.worldX();
        int y = truckUseCase.worldY();
        frames(count);
        return Math.abs(truckUseCase.worldX() - x) + Math.abs(truckUseCase.worldY() - y);
    }

    @Test
    void itPicksUpSpeedAndRollsOnWhenTheKeysAreLetGo() {
        fix();
        truckUseCase.speak();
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
        truckUseCase.speak();
        driven(20, GameAction.RIGHT);

        driven(1, GameAction.DOWN);
        assertTrue(truckUseCase.walkFrame().name().endsWith("down_right"), truckUseCase.walkFrame().name());
        driven(10, GameAction.DOWN);
        assertTrue(truckUseCase.walkFrame().name().contains("driven_down_"), truckUseCase.walkFrame().name());
    }

    @Test
    void atTheWheelNobodyReachesThePlayer() {
        fix();
        truckUseCase.speak();
        int life = playerUseCase.life().current();

        playerUseCase.combat().takeHit(new ZombieUseCase(game));

        assertEquals(life, playerUseCase.life().current());
    }

    @Test
    void aGameSavedAtTheWheelGoesOnAtTheWheel() {
        fix();
        game.truck().park(new TruckState.Parking(COL * TILE, ROW * TILE, Direction.RIGHT));
        playerUseCase.moveTo(COL * TILE + 24, ROW * TILE + 40);

        frames(1);

        assertTrue(playerUseCase.isDriving());
    }
}
