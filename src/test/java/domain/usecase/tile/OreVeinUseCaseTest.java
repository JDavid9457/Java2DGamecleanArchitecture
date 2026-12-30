package domain.usecase.tile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.game.Ore;
import domain.model.hack.HackOrder;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.AxeUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.PickaxeUseCase;
import domain.usecase.item.WeaponUseCase;
import domain.usecase.monster.GuardBrainUseCase;
import domain.usecase.monster.RobotUseCase;
import infrastructure.drivenadapters.render.TileCatalog;

/** The gold mine: breaking veins by hand, sending a robot to dig, and the dark. */
class OreVeinUseCaseTest {

    private static final int TILE = 48;
    private static final int MINE = GameMap.GOLD_MINE.ordinal();
    private static final int COL = 12;
    private static final int ROW = 12;
    private static final int LONG_ENOUGH = 4000;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();

    @BeforeEach
    void anEmptyMine() {
        game.world().goToMap(MINE);
        Arrays.fill(game.world().objectsHere(), null);
        Arrays.fill(game.world().monstersHere(), null);
        Arrays.fill(game.world().interactiveTilesHere(), null);
        playerUseCase.moveTo(COL * TILE, ROW * TILE);
    }

    private OreVeinUseCase vein(Ore ore, int col) {
        OreVeinUseCase vein = new OreVeinUseCase(game, ore, col, ROW);
        game.world().interactiveTilesHere()[0] = vein;
        return vein;
    }

    private void hold(WeaponUseCase weaponUseCase) {
        playerUseCase.inventory().add(weaponUseCase);
        playerUseCase.equipment().equip(weaponUseCase);
    }

    private void hitUntilItBreaks() {
        for (int i = 0; i < 2000 && game.world().interactiveTilesHere()[0] instanceof OreVeinUseCase; i++) {
            playerUseCase.combat().damageInteractiveTile(0);
            game.world().interactiveTilesHere()[0].update();
        }
    }

    private RobotUseCase digger() {
        RobotUseCase robotUseCase = new RobotUseCase(game);
        robotUseCase.moveTo((COL + 1) * TILE, ROW * TILE);
        robotUseCase.takeOver();
        game.world().monstersHere()[0] = robotUseCase;
        return robotUseCase;
    }

    private long inTheBag(ItemId id) {
        return playerUseCase.inventory().items().stream().filter(item -> item.id() == id)
                .mapToInt(ItemUseCase::amount).sum();
    }

    @ParameterizedTest
    @EnumSource(Ore.class)
    void thePickaxeGetsOutWhatIsInIt(Ore ore) {
        vein(ore, COL + 1);
        hold(new PickaxeUseCase(game.events()));

        hitUntilItBreaks();

        assertInstanceOf(RubbleUseCase.class, game.world().interactiveTilesHere()[0]);
        ItemUseCase found = Stream.of(game.world().objectsHere()).filter(Objects::nonNull).findFirst().orElseThrow();
        assertEquals(ore.item(), found.id());
        assertEquals(ore.price(), found.price());
    }

    @Test
    void anAxeDoesNothingToIt() {
        OreVeinUseCase vein = vein(Ore.GOLD, COL + 1);
        hold(new AxeUseCase(game.events()));
        int life = vein.life().current();

        playerUseCase.combat().damageInteractiveTile(0);

        assertEquals(life, vein.life().current());
        assertSame(vein, game.world().interactiveTilesHere()[0]);
    }

    @Test
    void aRobotDigsAndBringsWhatItFinds() {
        vein(Ore.GOLD, COL + 6);
        RobotUseCase robotUseCase = digger();

        robotUseCase.obey(HackOrder.WORK);
        for (int i = 0; i < LONG_ENOUGH && inTheBag(ItemId.GOLD_NUGGET) == 0; i++) {
            game.world().update();
        }

        assertEquals(1, inTheBag(ItemId.GOLD_NUGGET));
        assertTrue(robotUseCase.carried().isEmpty());
        game.world().update();
        assertInstanceOf(GuardBrainUseCase.class, robotUseCase.brain());
    }

    // From (4, 11) it once went up and down for ever, a whole tile each time
    @ParameterizedTest
    @ValueSource(ints = { -6, -3, 0, 4 })
    void itDoesNotGetLostOnTheWayBack(int offset) {
        TileCatalog.definitions().forEach(tile -> game.tileMap().setSolid(tile.number(), tile.solid()));
        game.world().interactiveTilesHere()[0] = new OreVeinUseCase(game, Ore.SILVER, 3, ROW);
        playerUseCase.moveTo(COL * TILE, (ROW - 1) * TILE);
        RobotUseCase robotUseCase = digger();
        robotUseCase.moveTo(4 * TILE + offset, (ROW - 1) * TILE - 5);

        robotUseCase.obey(HackOrder.WORK);
        for (int i = 0; i < LONG_ENOUGH && inTheBag(ItemId.SILVER_ORE) == 0; i++) {
            game.world().update();
        }

        assertEquals(1, inTheBag(ItemId.SILVER_ORE));
    }

    @Test
    void withTheBagFullItLeavesItOnTheFloor() {
        while (!playerUseCase.inventory().isFull()) {
            playerUseCase.inventory().add(new AxeUseCase(game.events()));
        }
        vein(Ore.RUBY, COL + 3);
        RobotUseCase robotUseCase = digger();

        robotUseCase.obey(HackOrder.WORK);
        for (int i = 0; i < LONG_ENOUGH && !(robotUseCase.brain() instanceof GuardBrainUseCase); i++) {
            game.world().update();
        }

        assertEquals(0, inTheBag(ItemId.RUBY));
        assertTrue(Stream.of(game.world().objectsHere()).filter(Objects::nonNull)
                .anyMatch(item -> item.id() == ItemId.RUBY));
    }

    @Test
    void itIsAlwaysDarkInTheMineAndNeverInAHouse() {
        assertTrue(game.isDarkHere());

        game.world().goToMap(GameMap.HOUSE_FAMILY.ordinal());

        assertFalse(game.isDarkHere());
    }
}
