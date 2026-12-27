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
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.item.Axe;
import domain.usecase.item.Item;
import domain.usecase.item.Pickaxe;
import domain.usecase.item.Weapon;
import domain.usecase.monster.GuardBrain;
import domain.usecase.monster.Robot;
import infrastructure.drivenadapters.render.TileCatalog;

/** The gold mine: breaking veins by hand, sending a robot to dig, and the dark. */
class OreVeinTest {

    private static final int TILE = 48;
    private static final int MINE = GameMap.GOLD_MINE.ordinal();
    private static final int COL = 12;
    private static final int ROW = 12;
    private static final int LONG_ENOUGH = 4000;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final Player player = game.player();

    @BeforeEach
    void anEmptyMine() {
        game.world().goToMap(MINE);
        Arrays.fill(game.world().objectsHere(), null);
        Arrays.fill(game.world().monstersHere(), null);
        Arrays.fill(game.world().interactiveTilesHere(), null);
        player.moveTo(COL * TILE, ROW * TILE);
    }

    private OreVein vein(Ore ore, int col) {
        OreVein vein = new OreVein(game, ore, col, ROW);
        game.world().interactiveTilesHere()[0] = vein;
        return vein;
    }

    private void hold(Weapon weapon) {
        player.inventory().add(weapon);
        player.equipment().equip(weapon);
    }

    private void hitUntilItBreaks() {
        for (int i = 0; i < 2000 && game.world().interactiveTilesHere()[0] instanceof OreVein; i++) {
            player.combat().damageInteractiveTile(0);
            game.world().interactiveTilesHere()[0].update();
        }
    }

    private Robot digger() {
        Robot robot = new Robot(game);
        robot.moveTo((COL + 1) * TILE, ROW * TILE);
        robot.takeOver();
        game.world().monstersHere()[0] = robot;
        return robot;
    }

    private long inTheBag(ItemId id) {
        return player.inventory().items().stream().filter(item -> item.id() == id).mapToInt(Item::amount).sum();
    }

    @ParameterizedTest
    @EnumSource(Ore.class)
    void thePickaxeGetsOutWhatIsInIt(Ore ore) {
        vein(ore, COL + 1);
        hold(new Pickaxe(game.events()));

        hitUntilItBreaks();

        assertInstanceOf(Rubble.class, game.world().interactiveTilesHere()[0]);
        Item found = Stream.of(game.world().objectsHere()).filter(Objects::nonNull).findFirst().orElseThrow();
        assertEquals(ore.item(), found.id());
        assertEquals(ore.price(), found.price());
    }

    @Test
    void anAxeDoesNothingToIt() {
        OreVein vein = vein(Ore.GOLD, COL + 1);
        hold(new Axe(game.events()));
        int life = vein.life().current();

        player.combat().damageInteractiveTile(0);

        assertEquals(life, vein.life().current());
        assertSame(vein, game.world().interactiveTilesHere()[0]);
    }

    @Test
    void aRobotDigsAndBringsWhatItFinds() {
        vein(Ore.GOLD, COL + 6);
        Robot robot = digger();

        robot.obey(HackOrder.WORK);
        for (int i = 0; i < LONG_ENOUGH && inTheBag(ItemId.GOLD_NUGGET) == 0; i++) {
            game.world().update();
        }

        assertEquals(1, inTheBag(ItemId.GOLD_NUGGET));
        assertTrue(robot.carried().isEmpty());
        game.world().update();
        assertInstanceOf(GuardBrain.class, robot.brain());
    }

    // From (4, 11) it once went up and down for ever, a whole tile each time
    @ParameterizedTest
    @ValueSource(ints = { -6, -3, 0, 4 })
    void itDoesNotGetLostOnTheWayBack(int offset) {
        TileCatalog.definitions().forEach(tile -> game.tileMap().setSolid(tile.number(), tile.solid()));
        game.world().interactiveTilesHere()[0] = new OreVein(game, Ore.SILVER, 3, ROW);
        player.moveTo(COL * TILE, (ROW - 1) * TILE);
        Robot robot = digger();
        robot.moveTo(4 * TILE + offset, (ROW - 1) * TILE - 5);

        robot.obey(HackOrder.WORK);
        for (int i = 0; i < LONG_ENOUGH && inTheBag(ItemId.SILVER_ORE) == 0; i++) {
            game.world().update();
        }

        assertEquals(1, inTheBag(ItemId.SILVER_ORE));
    }

    @Test
    void withTheBagFullItLeavesItOnTheFloor() {
        while (!player.inventory().isFull()) {
            player.inventory().add(new Axe(game.events()));
        }
        vein(Ore.RUBY, COL + 3);
        Robot robot = digger();

        robot.obey(HackOrder.WORK);
        for (int i = 0; i < LONG_ENOUGH && !(robot.brain() instanceof GuardBrain); i++) {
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
