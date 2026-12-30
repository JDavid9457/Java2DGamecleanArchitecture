package domain.usecase.villager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import domain.model.errand.ErrandId;
import domain.model.errand.ErrandState;
import domain.model.game.Ammo;
import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.geometry.Direction;
import domain.model.text.GameText;
import domain.model.villager.Neighbour;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.MagicBookUseCase;

/** The neighbours: what they want, where they stroll and where they sleep. */
class VillageTest {

    private static final int TILE = 48;
    private static final int NIGHT = 13 * 60;
    private static final int TO_MORNING = 11 * 60;

    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final PlayerUseCase playerUseCase = game.player();
    private final OldManUseCase oldManUseCase = new OldManUseCase(game);
    private final VillagerUseCase bruno = new VillagerUseCase(game, Neighbour.BRUNO, new BottlesErrandUseCase(game));

    @BeforeEach
    void nothingOnTheMaps() {
        Stream.of(game.world().objects).forEach(objects -> Arrays.fill(objects, null));
        Stream.of(game.world().npcs).forEach(npcs -> Arrays.fill(npcs, null));
        playerUseCase.setCoins(10);
    }

    private long booksInTheRuins() {
        return Arrays.stream(game.world().objects[GameMap.WORLD.ordinal()])
                .filter(item -> item != null && item.id() == ItemId.MAGIC_BOOK
                        && item.worldX() == LostBookErrandUseCase.PLACE.col() * TILE
                        && item.worldY() == LostBookErrandUseCase.PLACE.row() * TILE)
                .count();
    }

    @Test
    void theBookIsInTheRuinsOnceTheOldManAsksForIt() {
        assertEquals(0, booksInTheRuins());

        oldManUseCase.speak();
        oldManUseCase.speak();

        assertEquals(1, booksInTheRuins());
        assertEquals(ErrandState.ASKED, game.errands().state(ErrandId.LOST_BOOK));
    }

    @Test
    void theOldManPaysForHisBookOnce() {
        oldManUseCase.speak();
        playerUseCase.inventory().add(new MagicBookUseCase(game.events()));

        oldManUseCase.speak();
        oldManUseCase.speak();

        assertEquals(10 + LostBookErrandUseCase.REWARD, playerUseCase.wallet().coins());
        assertTrue(playerUseCase.inventory().items().stream().noneMatch(item -> item.id() == ItemId.MAGIC_BOOK));
        assertEquals(ErrandState.DONE, game.errands().state(ErrandId.LOST_BOOK));
    }

    @Test
    void aBookThatWasSoldGoesBackToTheRuins() {
        oldManUseCase.speak();
        Arrays.fill(game.world().objects[GameMap.WORLD.ordinal()], null);

        oldManUseCase.speak();

        assertEquals(1, booksInTheRuins());
    }

    @Test
    void brunoTurnsBottlesIntoMolotovs() {
        playerUseCase.pouch().add(Ammo.BOTTLE, BottlesErrandUseCase.BOTTLES - 1);
        bruno.speak();
        bruno.speak();
        assertEquals(0, playerUseCase.pouch().count(Ammo.MOLOTOV));

        playerUseCase.pouch().add(Ammo.BOTTLE, 3);
        bruno.speak();

        assertEquals(BottlesErrandUseCase.MOLOTOVS, playerUseCase.pouch().count(Ammo.MOLOTOV));
        assertEquals(2, playerUseCase.pouch().count(Ammo.BOTTLE));
    }

    @Test
    void whoWantsNothingJustTalks() {
        new VillagerUseCase(game, Neighbour.ANA).speak();

        assertTrue(((FakePorts.Events) game.events()).dialogues.contains(GameText.ANA_DIALOGUES.lines().get(0)));
    }

    @Test
    void theyDoNotStrayFarFromTheirPlace() {
        game.tileMap().setLayout(0, new int[100][100]);
        VillagerUseCase elena = new VillagerUseCase(game, Neighbour.ELENA);
        elena.moveTo(50 * TILE, 70 * TILE);
        playerUseCase.moveTo(5 * TILE, 5 * TILE);

        for (int i = 0; i < 20_000; i++) {
            elena.update();
            int far = Math.max(Math.abs(elena.worldX() - 50 * TILE), Math.abs(elena.worldY() - 70 * TILE));
            assertTrue(far <= (VillagerUseCase.STROLL_TILES + 1) * TILE, "at " + far);
        }
    }

    @Test
    void atNightTheySleepAtHomeAndAtDawnTheyComeBack() {
        VillagerUseCase elena = new VillagerUseCase(game, Neighbour.ELENA);
        elena.moveTo(57 * TILE, 47 * TILE);
        playerUseCase.moveTo(20 * TILE, 80 * TILE);
        game.world().npcs[0][2] = elena;
        int house = Neighbour.ELENA.home().map();

        game.clock().advance(NIGHT);
        game.nightShift().update();
        assertSame(elena, game.world().npcs[house][0]);
        assertEquals(Neighbour.ELENA.home().col() * TILE, elena.worldX());

        game.world().goToMap(house);
        game.clock().advance(TO_MORNING);
        game.nightShift().update();
        assertSame(elena, game.world().npcs[house][0], "the player is with her");

        game.world().goToMap(0);
        game.nightShift().update();
        assertSame(elena, game.world().npcs[0][2]);
        assertEquals(57 * TILE, elena.worldX());
        assertTrue(Arrays.stream(game.world().npcs[house]).allMatch(npc -> npc == null));
    }

    @Test
    void theComputersOfTheHousesSaveTheGame() {
        game.placeAllEntities();

        for (GameMap house : new GameMap[] { GameMap.HOUSE_FAMILY, GameMap.HOUSE_OLD_MAN, GameMap.HOUSE_WORKSHOP }) {
            ItemUseCase computer = game.world().objects[house.ordinal()][0];
            assertTrue(computer.isSolid());
            assertFalse(computer.pickUp(playerUseCase));
            assertTrue(computer.interact(playerUseCase));
        }
    }

    // A house at row 5 with its door at column 5: walls to the left, to the right and above
    private void buildDoor() {
        int wall = 40;
        int map = game.world().currentMap();
        game.tileMap().setSolid(wall, true);
        int[][] ground = new int[20][20];
        ground[4][5] = wall;
        ground[6][5] = wall;
        for (int col = 4; col <= 6; col++) {
            ground[col][4] = wall;
        }
        game.tileMap().setLayout(map, ground);
        playerUseCase.moveTo(15 * TILE, 15 * TILE);
    }

    @Test
    void nobodyWalksIntoADoorway() {
        buildDoor();
        bruno.moveTo(5 * TILE, 6 * TILE - TILE / 4);
        bruno.face(Direction.UP);

        bruno.checkCollision();

        assertTrue(bruno.isBlocked());
    }

    @Test
    void whoeverIsInADoorwayLeavesIt() {
        buildDoor();
        bruno.moveTo(5 * TILE, 5 * TILE);

        for (int frame = 0; frame < TILE; frame++) {
            bruno.update();
        }

        assertTrue(bruno.worldY() >= 6 * TILE - TILE / 2, "still at the door: " + bruno.worldY());
    }
}
