package domain.usecase.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.model.map.Region;
import domain.model.map.Roads;
import domain.model.pathfinding.GridPoint;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.ports.StoragePorts;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.monster.GreenSlimeUseCase;
import domain.usecase.monster.RobotKindUseCase;
import domain.usecase.monster.RobotUseCase;
import domain.usecase.vehicle.SparePartsUseCase;
import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The slimes in their woods, the robots on the roads and the parts of the truck, on the real map. */
class BigWorldTest {

    private static final int TILE = 48;
    private static final int COLS = 156;
    private static final int ROWS = 140;
    private static final int THREE_MINUTES = 3 * 60 * 60;

    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(), new StoragePorts(new ResourceMapLoader(), FakePorts.storage().saves(),
                    FakePorts.storage().thumbnails()), new FakePorts.Input(),
                    new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(),
                            new ResourceTextRepository())),
            new UiStateUseCase(), new FakePorts.Events());

    @BeforeEach
    void theRealMap() {
        TileCatalog.definitions().forEach(tile -> game.tileMap().setSolid(tile.number(), tile.solid()));
        game.placeAllEntities();
        Arrays.fill(game.world().monsters[0], null);
    }

    private Set<GridPoint> reachable() {
        Set<GridPoint> seen = new HashSet<>(Set.of(new GridPoint(50, 66)));
        Deque<GridPoint> next = new ArrayDeque<>(seen);
        while (!next.isEmpty()) {
            GridPoint at = next.poll();
            Stream.of(Direction.values()).filter(way -> at.col() + way.dx() >= 0 && at.row() + way.dy() >= 0)
                    .map(way -> new GridPoint(at.col() + way.dx(), at.row() + way.dy()))
                    .filter(to -> to.col() < COLS && to.row() < ROWS && !game.tileMap().isSolid(0, to.col(), to.row()))
                    .filter(seen::add).forEach(next::add);
        }
        return seen;
    }

    private static Stream<GridPoint> tilesBetween(GridPoint from, GridPoint to) {
        int steps = Math.max(Math.abs(to.col() - from.col()), Math.abs(to.row() - from.row()));
        return IntStream.rangeClosed(0, steps).mapToObj(i -> new GridPoint(
                from.col() + (to.col() - from.col()) * i / steps, from.row() + (to.row() - from.row()) * i / steps));
    }

    @Test
    void theRoadsAreStraightAndOpenAndGoRoundTheRefuges() {
        for (GridPoint from : Roads.crossings()) {
            for (GridPoint to : Roads.from(from)) {
                assertTrue(from.col() == to.col() || from.row() == to.row(), from + " " + to);
                tilesBetween(from, to).forEach(tile -> {
                    assertFalse(game.tileMap().isSolid(0, tile.col(), tile.row()), "shut at " + tile);
                    assertFalse(RefugeUseCase.ANY.keepsAway(0, tile), "refuge at " + tile);
                    assertFalse(Region.VILLAGE.contains(tile), "village at " + tile);
                });
            }
        }
    }

    @Test
    void thePartsOfTheTruckAreFarFromEachOtherAndCanBeReached() {
        Set<GridPoint> ground = reachable();
        new SparePartsUseCase(game).scatter();
        List<GridPoint> parts = new SparePartsUseCase(game).onTheFloor()
                .map(part -> new GridPoint(part.worldX() / TILE, part.worldY() / TILE)).toList();

        assertEquals(4, parts.size());
        for (GridPoint one : parts) {
            assertTrue(ground.contains(one), "shut in at " + one);
            parts.stream().filter(other -> !other.equals(one)).forEach(other -> assertTrue(
                    Math.hypot(one.col() - other.col(), one.row() - other.row()) > 30, one + " " + other));
        }
    }

    @ParameterizedTest
    @EnumSource(value = RobotKindUseCase.class, names = { "GUARD", "WAR", "ROCKET", "FACTORY", "DRONE" })
    void aRobotOnPatrolGoesFar(RobotKindUseCase kind) {
        game.player().moveTo(12 * TILE, 40 * TILE);
        RobotUseCase robot = kind.build(game);
        robot.patrolTheRoads();
        robot.moveTo(100 * TILE, 40 * TILE);
        game.world().addMonster(0, robot);
        Set<GridPoint> crossings = new HashSet<>();

        for (int i = 0; i < THREE_MINUTES; i++) {
            robot.update();
            GridPoint here = robot.senses().ownTile();
            assertFalse(RefugeUseCase.ANY.keepsAway(0, here));
            if (Roads.crossings().contains(here)) {
                crossings.add(here);
            }
        }

        assertTrue(crossings.size() >= 3, kind + " only got to " + crossings);
    }

    @Test
    void aSlimeAfterThePlayerStopsAtTheEdgeOfItsWoods() {
        GreenSlimeUseCase slime = new GreenSlimeUseCase(game);
        slime.moveTo(108 * TILE, 21 * TILE);
        game.world().addMonster(0, slime);
        game.player().moveTo(102 * TILE, 21 * TILE);

        for (int i = 0; i < THREE_MINUTES / 3; i++) {
            slime.steps().chase(game.player());
            slime.update();
            assertTrue(Region.SLIME_WOODS.contains(slime.senses().ownTile()));
        }
    }
}
