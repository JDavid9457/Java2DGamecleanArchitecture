package domain.usecase.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.animal.PetKind;
import domain.model.character.Edge;
import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GridSize;
import domain.model.geometry.Direction;
import domain.model.pathfinding.FloodSearch;
import domain.model.pathfinding.GridPoint;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.ports.StoragePorts;
import domain.model.text.GameText;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.animal.ChickenUseCase;
import domain.usecase.animal.DeerUseCase;
import domain.usecase.animal.PetUseCase;
import domain.usecase.animal.WolfUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.ImpactUseCase;
import domain.usecase.entity.PlayerCombatUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.machine.AiCoreUseCase;
import domain.usecase.monster.BanditUseCase;
import domain.usecase.monster.DroneRobotUseCase;
import domain.usecase.monster.FactoryRobotUseCase;
import domain.usecase.monster.GreenSlimeUseCase;
import domain.usecase.monster.MedicRobotUseCase;
import domain.usecase.monster.RobotKindUseCase;
import domain.usecase.monster.RobotUseCase;
import domain.usecase.monster.SapperRobotUseCase;
import domain.usecase.monster.SoldierUseCase;
import domain.usecase.monster.WarRobotUseCase;
import domain.usecase.monster.ZombieUseCase;
import domain.usecase.projectile.LaserUseCase;
import domain.usecase.scene.CompanionsUseCase;
import domain.usecase.villager.VillagerUseCase;
import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.render.TileCatalog;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The fenced town: people and domestic animals live there, and nothing dangerous comes near. */
class RefugeUseCaseTest {

    private static final int TILE = 48;
    private static final int WORLD = GameMap.WORLD.ordinal();
    private static final int LABORATORY = GameMap.LABORATORY.ordinal();
    private static final int NIGHT = 13 * 60;
    private static final GridPoint GATE = new GridPoint(46, 69);
    private static final GridPoint SQUARE = new GridPoint(40, 69);
    private static final GridPoint ROAD = new GridPoint(52, 69);

    private final FakePorts.Events events = new FakePorts.Events();
    private final GameContextUseCase game = GameContextUseCase.create(new GameDimensions(TILE, new GridSize(20, 12)),
            new GamePorts(new FakePorts.Audio(),
                    new StoragePorts(new ResourceMapLoader(), FakePorts.storage().saves(), FakePorts.storage()
                    .thumbnails()),
                    new FakePorts.Input(), new SettingsPorts(new FakePorts.Settings(), new FakePorts.Display(),
                    new ResourceTextRepository())),
            new UiStateUseCase(), events);
    private final PlayerUseCase playerUseCase = game.player();

    static Stream<Function<Surroundings, EntityUseCase>> dangers() {
        return Stream.of(ZombieUseCase::new, RobotUseCase::new, WarRobotUseCase::new, FactoryRobotUseCase::new,
                SapperRobotUseCase::new, RobotKindUseCase.MISSILE::build, RobotKindUseCase.ROCKET::build,
                DroneRobotUseCase::new, MedicRobotUseCase::new,
                 SoldierUseCase::new, BanditUseCase::new, GreenSlimeUseCase::new, WolfUseCase::new, DeerUseCase::new);
    }

    @BeforeEach
    void theRealMaps() {
        TileCatalog.definitions().forEach(tile -> game.tileMap().setSolid(tile.number(), tile.solid()));
        game.placeAllEntities();
    }

    private void alone() {
        Stream.of(game.world().monsters).forEach(monsters -> Arrays.fill(monsters, null));
        Stream.of(game.world().npcs).forEach(npcs -> Arrays.fill(npcs, null));
    }

    private <T extends EntityUseCase> T put(T who, GridPoint tile) {
        who.moveTo(tile.col() * TILE, tile.row() * TILE);
        game.world().addMonster(game.world().currentMap(), who);
        return who;
    }

    private void playerAt(GridPoint tile) {
        playerUseCase.moveTo(tile.col() * TILE, tile.row() * TILE);
    }

    private static GridPoint tileOf(EntityUseCase who) {
        var box = who.solidBoxInWorld();
        return new GridPoint((box.x() + box.width() / 2) / TILE, (box.y() + box.height() / 2) / TILE);
    }

    private boolean isKeptAway(EntityUseCase who) {
        return RefugeUseCase.TOWN.keepsAway(WORLD, tileOf(who));
    }

    // Everything the player could walk on from a tile, when a few tiles are shut
    private boolean canWalk(GridPoint from, GridPoint to, List<GridPoint> shut) {
        boolean[][] solid = new boolean[100][100];
        for (int col = 0; col < 100; col++) {
            for (int row = 0; row < 100; row++) {
                solid[col][row] = game.tileMap().isSolid(WORLD, col, row) || shut.contains(new GridPoint(col, row));
            }
        }
        return !new FloodSearch(solid).wayToNearest(from, to::equals).isEmpty();
    }

    @Test
    void theGateIsTheOnlyWayIn() {
        assertTrue(canWalk(ROAD, SQUARE, List.of()));
        assertFalse(canWalk(ROAD, SQUARE, List.of(GATE, new GridPoint(46, 70))));
    }

    @Test
    void noMonsterStartsNearIt() {
        List<EntityUseCase> near = Stream.of(game.world().monsters[WORLD]).filter(Objects::nonNull)
                .filter(this::isKeptAway).toList();

        assertTrue(near.stream().allMatch(ChickenUseCase.class::isInstance), near.toString());
        assertEquals(2, near.size());
    }

    @Test
    void nobodyStartsInsideAWall() {
        for (GameMap map : List.of(GameMap.WORLD, GameMap.LABORATORY, GameMap.TOWN_FARM, GameMap.TOWN_COTTAGE)) {
            int index = map.ordinal();
            Stream.of(Stream.of(game.world().npcs[index]), Stream.of(game.world().monsters[index]),
                    Stream.of(game.world().objects[index])).flatMap(all -> all).filter(Objects::nonNull)
                    .forEach(who -> assertFalse(game.tileMap().isSolid(index, who.worldX() / TILE, who.worldY() / TILE),
                            who.name() + " on " + map));
        }
    }

    // The player stands at the gate, on the inside: they come for them from the road and never get near
    @ParameterizedTest
    @MethodSource("dangers")
    void nothingDangerousComesNear(Function<Surroundings, EntityUseCase> create) {
        alone();
        playerAt(new GridPoint(45, 69));
        EntityUseCase danger = put(create.apply(game), new GridPoint(50, 69));
        int life = playerUseCase.life().current();

        for (int i = 0; i < 60 * 60; i++) {
            danger.update();
            assertFalse(isKeptAway(danger), danger.name() + " at " + tileOf(danger));
        }

        assertEquals(life, playerUseCase.life().current());
    }

    @Test
    void aZombieOutsideThatHuntsStillHunts() {
        alone();
        playerAt(new GridPoint(50, 66));
        ZombieUseCase zombieUseCase = put(new ZombieUseCase(game), new GridPoint(50, 71));

        for (int i = 0; i < 600 && zombieUseCase.senses().tilesToPlayer() > 1.5; i++) {
            zombieUseCase.update();
        }

        assertTrue(zombieUseCase.senses().tilesToPlayer() <= 1.5);
    }

    @Test
    void aPushDoesNotThrowThemInEither() {
        alone();
        playerAt(new GridPoint(55, 69));
        playerUseCase.face(Direction.LEFT);
        ZombieUseCase zombieUseCase = put(new ZombieUseCase(game), new GridPoint(49, 69));

        for (int i = 0; i < 20; i++) {
            playerUseCase.combat().damageMonster(0, new PlayerCombatUseCase.Hit(0, 10,
                    ImpactUseCase.of(playerUseCase, Edge.BLUNT)));
            zombieUseCase.update();
            assertFalse(isKeptAway(zombieUseCase));
        }
    }

    @Test
    void whoeverIsAlreadyInsideCanWalkOutButNotFurtherIn() {
        GridPoint margin = new GridPoint(48, 69);

        assertFalse(RefugeUseCase.TOWN.isFurtherIn(WORLD, margin, new GridPoint(49, 69)));
        assertTrue(RefugeUseCase.TOWN.isFurtherIn(WORLD, margin, new GridPoint(47, 69)));
        assertFalse(RefugeUseCase.TOWN.shelters(WORLD, margin));
        assertTrue(RefugeUseCase.TOWN.shelters(WORLD, GATE));
        assertTrue(RefugeUseCase.TOWN.shelters(LABORATORY, new GridPoint(3, 3)));
        assertFalse(RefugeUseCase.TOWN.keepsAway(GameMap.GOLD_MINE.ordinal(), GATE));
    }

    @Test
    void theirShotsDoNotFlyIn() {
        alone();
        SoldierUseCase soldierUseCase = put(new SoldierUseCase(game), new GridPoint(49, 69));
        soldierUseCase.face(Direction.LEFT);
        LaserUseCase shot = new LaserUseCase(game);
        shot.launchFrom(soldierUseCase);

        for (int i = 0; i < 200 && shot.isAlive(); i++) {
            shot.update();
        }

        assertFalse(shot.isAlive());
        assertTrue(shot.worldX() > 45 * TILE, "at " + shot.worldX() / TILE);
    }

    // A shot, or whoever walks on the first row, looks at a tile that does not exist
    @Test
    void nothingBreaksAtTheEdgeOfAMap() {
        alone();
        SoldierUseCase soldierUseCase = put(new SoldierUseCase(game), new GridPoint(3, 0));
        soldierUseCase.face(Direction.UP);
        LaserUseCase shot = new LaserUseCase(game);
        shot.launchFrom(soldierUseCase);

        for (int i = 0; i < 200 && shot.isAlive(); i++) {
            shot.update();
        }
        soldierUseCase.moveTo(0, -30);
        soldierUseCase.checkCollision();

        assertFalse(shot.isAlive());
    }

    @Test
    void theDeadDoNotRiseNearIt() {
        alone();
        playerAt(ROAD);
        game.clock().advance(NIGHT);

        for (int i = 0; i < 60 * 60 * 3; i++) {
            game.nightShift().update();
            // Those that are up go away, so that others keep rising in other places
            if (i % 240 == 239) {
                Stream.of(game.world().monsters[WORLD]).filter(ZombieUseCase.class::isInstance)
                        .forEach(zombieUseCase -> assertFalse(isKeptAway(zombieUseCase), "rose at "
                        + tileOf(zombieUseCase)));
                Stream.of(game.world().monsters[WORLD]).filter(Objects::nonNull).forEach(EntityUseCase::vanish);
                Arrays.fill(game.world().monsters[WORLD], null);
            }
        }
    }

    @Test
    void aRobotOfThePlayerGoesInWithThemAndAnotherOneDoesNot() {
        alone();
        playerAt(ROAD);
        RobotUseCase robotUseCase = put(new RobotUseCase(game), new GridPoint(53, 71));
        robotUseCase.takeOver();
        playerAt(SQUARE);

        IntStream.range(0, 900).forEach(i -> robotUseCase.update());
        assertTrue(RefugeUseCase.TOWN.shelters(WORLD, tileOf(robotUseCase)), "it is at " + tileOf(robotUseCase));
        assertTrue(new RobotUseCase(game).staysOutOfRefuges());

        new CompanionsUseCase(game).travel(() -> game.world().goToMap(LABORATORY));
        assertTrue(Stream.of(game.world().monstersHere()).anyMatch(who -> who == robotUseCase));
    }

    @Test
    void peopleAndAnimalsLiveInsideAndDoNotStrayFromIt() {
        List<EntityUseCase> people = Stream.of(game.world().npcs[WORLD])
                .filter(who -> who != null && RefugeUseCase.TOWN.shelters(WORLD, tileOf(who))).toList();
        playerAt(new GridPoint(5, 5));

        assertEquals(3, people.stream().filter(VillagerUseCase.class::isInstance).count());
        assertEquals(6, people.stream().filter(PetUseCase.class::isInstance).count());
        for (int i = 0; i < 20_000; i++) {
            people.forEach(EntityUseCase::update);
        }
        people.forEach(who -> assertTrue(RefugeUseCase.TOWN.keepsAway(WORLD, tileOf(who)), who.name() + " at "
                + tileOf(who)));
    }

    @Test
    void theAnimalsStayOutAtNightAndPeopleGoHome() {
        playerAt(new GridPoint(10, 10));
        game.clock().advance(NIGHT);
        game.nightShift().update();

        List<EntityUseCase> out = Stream.of(game.world().npcs[WORLD]).filter(Objects::nonNull).toList();

        assertEquals(12, out.stream().filter(PetUseCase.class::isInstance).count());
        assertTrue(out.stream().noneMatch(VillagerUseCase.class::isInstance));
        assertEquals(2, Stream.of(game.world().npcs[GameMap.TOWN_FARM.ordinal()])
                .filter(VillagerUseCase.class::isInstance).count());
        assertEquals(1, Stream.of(game.world().npcs[GameMap.TOWN_COTTAGE.ordinal()]).filter(Objects::nonNull).count());
    }

    @ParameterizedTest
    @EnumSource(PetKind.class)
    void anAnimalAnswersWithItsNoiseAndNoWindow(PetKind kind) {
        int windows = events.dialogues.size();
        PetUseCase petUseCase = new PetUseCase(game, kind);
        petUseCase.moveTo(game.player().worldX(), game.player().worldY());

        petUseCase.speak();

        assertEquals(kind.noise().text(), petUseCase.speech().line().orElseThrow());
        assertEquals(kind.sound(), events.sounds.get(events.sounds.size() - 1));
        assertEquals(windows, events.dialogues.size());
    }

    @Test
    void theIntelligenceOfTheLaboratoryIsSwitchedOff() {
        AiCoreUseCase core = Stream.of(game.world().npcs[LABORATORY]).filter(AiCoreUseCase.class::isInstance)
                .map(AiCoreUseCase.class::cast)
                .findFirst().orElseThrow();
        int x = core.worldX();
        int y = core.worldY();

        IntStream.range(0, 600).forEach(i -> core.update());
        core.speak();

        assertEquals(x, core.worldX());
        assertEquals(y, core.worldY());
        assertTrue(core.isObstacle());
        assertTrue(GameText.VEGA_SCREEN.lines().get(0).contains("DEACTIVATED"));
        assertEquals(GameText.VEGA_SCREEN.lines().get(0), events.dialogues.get(events.dialogues.size() - 1));
    }

    // Whoever comes in can get to the machine, to the laboratories and to the computer that saves the game
    @Test
    void theWholeLaboratoryCanBeVisited() {
        game.world().goToMap(LABORATORY);
        GridPoint door = new GridPoint(11, 13);

        for (GridPoint place : List.of(new GridPoint(19, 6), new GridPoint(4, 2), new GridPoint(4, 13),
                new GridPoint(9, 2),
                new GridPoint(22, 13))) {
            assertFalse(game.pathFinder().wayToNearest(door, place::equals, tile -> false).isEmpty(), "no way to "
                    + place);
        }
    }
}
