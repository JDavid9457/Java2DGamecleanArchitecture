package domain.usecase.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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
import domain.model.item.WeaponStat;
import domain.model.pathfinding.GridPoint;
import domain.model.save.SaveGame;
import domain.model.save.SaveSection;
import domain.model.vehicle.CarPart;
import domain.model.vehicle.TruckState;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.BootsUseCase;
import domain.usecase.item.BulletproofVestUseCase;
import domain.usecase.item.CashBundleUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.ShieldUseCase;
import domain.usecase.item.WeaponUseCase;
import domain.usecase.monster.RobotKindUseCase;
import domain.usecase.monster.RobotUseCase;

/** A real game saved, changed and loaded back: what the player sees must be the same. */
class SaveRoundTripTest {

    private static final int TILE = 48;

    // Slot of the axe in world.content.txt
    private static final int AXE_SLOT = 1;
    // The village computer in world.content.txt
    private static final int COMPUTER_COL = 52;
    private static final int COMPUTER_ROW = 52;
    private final GameContextUseCase game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
    private final ItemCatalogUseCase catalog = new ItemCatalogUseCase(game.events());
    private final MemorySaveGames repository = new MemorySaveGames();
    private final SaveGameUseCase saves = new SaveGameUseCase(repository, slot -> { },
            List.of(new WorldSaveUseCase(game, catalog), new AllySaveUseCase(game, kind -> kind.build(game)),
                    new PlayerSaveUseCase(game, catalog), new ExplorationSaveUseCase(game.explored()),
                    new ErrandSaveUseCase(game.errands()), new TruckSaveUseCase(game.truck())), Clock
                    .systemDefaultZone());
    private PlayerUseCase player;

    @BeforeEach
    void playABit() {
        game.placeAllEntities();
        player = game.player();
        // Not on the edge of a tile: the exact position must come back
        player.moveTo(10 * TILE + 7, 12 * TILE + 32);
        player.face(Direction.LEFT);
        player.setCoins(77);
        player.life().drain(2);
        player.mana().drain(1);
        // Took the axe (second object of the world, after the computer), equipped it and the blue shield, bought a
        // potion
        ItemUseCase axe = game.world().objects[0][AXE_SLOT];
        game.world().objects[0][AXE_SLOT] = null;
        player.inventory().add(axe);
        player.inventory().add(catalog.create(ItemId.BLUE_SHIELD));
        player.inventory().add(catalog.create(ItemId.RED_POTION));
        player.equip((WeaponUseCase) axe);
        player.equip((ShieldUseCase) player.inventory().get(4));
        // Cut the first dry tree
        game.world().interactiveTiles[0][0] = game.world().interactiveTiles[0][0].getDestroyedForm();
    }

    private void saveAndStartAgain() {
        saves.save(1);
        game.restart();
        saves.load(1);
        player = game.player();
    }

    @Test
    void thePlayerIsWhereTheyWereWithTheSameStats() {
        int life = player.life().current();
        int mana = player.mana().current();

        saveAndStartAgain();

        assertEquals(10 * TILE + 7, player.worldX());
        assertEquals(12 * TILE + 32, player.worldY());
        assertEquals(Direction.LEFT, player.direction());
        assertEquals(77, player.wallet().coins());
        assertEquals(life, player.life().current());
        assertEquals(mana, player.mana().current());
    }

    @Test
    void whoeverSavedIndoorsComesBackIndoors() {
        game.world().goToMap(GameMap.ROGELIO_REFUGE.ordinal());
        player.moveTo(3 * TILE, 2 * TILE);

        saveAndStartAgain();

        assertEquals(GameMap.ROGELIO_REFUGE.ordinal(), game.world().currentMap());
        assertEquals(3 * TILE, player.worldX());
        assertEquals(2 * TILE, player.worldY());
    }

    @Test
    void moneyOnTheFloorKeepsItsValue() {
        CashBundleUseCase pay = new CashBundleUseCase(game.events());
        pay.setAmount(6);
        game.world().objects[0][AXE_SLOT] = pay;

        saveAndStartAgain();

        int money = java.util.Arrays.stream(game.world().objects[0]).filter(CashBundleUseCase.class::isInstance)
                .map(CashBundleUseCase.class::cast).mapToInt(CashBundleUseCase::value).max().orElse(0);
        assertEquals(600, money);
    }

    @Test
    void theImprovedWeaponAndItsBulletsComeBack() {
        player.weapon().tuning().setLevel(WeaponStat.DAMAGE, 2);
        player.equip(player.weapon());
        int attack = player.attack();
        player.pouch().add(Ammo.SHELL, 7);
        player.pouch().add(Ammo.EXPLOSIVE, 3);

        saveAndStartAgain();

        assertEquals("+2", player.weapon().mark());
        assertEquals(attack, player.attack());
        assertEquals(7, player.pouch().count(Ammo.SHELL));
        assertEquals(3, player.pouch().count(Ammo.EXPLOSIVE));
    }

    @Test
    void aStackOfPotionsComesBackWithItsCount() {
        player.inventory().items().get(5).setAmount(4);

        saveAndStartAgain();

        assertEquals(4, player.inventory().get(5).amount());
    }

    @Test
    void theInventoryAndWhatIsHeldComeBack() {
        saveAndStartAgain();

        List<ItemId> ids = player.inventory().items().stream().map(ItemUseCase::id).toList();
        assertEquals(List.of(ItemId.NORMAL_SWORD, ItemId.WOOD_SHIELD, ItemId.KEY, ItemId.AXE, ItemId.BLUE_SHIELD,
                ItemId.RED_POTION), ids);
        assertSame(player.inventory().get(3), player.equipment().weapon());
        assertSame(player.inventory().get(4), player.equipment().shield());
        assertEquals(player.growth().calculateAttack(), player.attack());
    }

    @Test
    void takenItemsAndCutTreesStayThatWay() {
        saveAndStartAgain();

        long axesOnTheMap = Arrays.stream(game.world().objects[0])
                .filter(item -> item != null && item.id() == ItemId.AXE).count();
        assertEquals(1, axesOnTheMap, "only the one of the southern fields is left");
        assertNotNull(game.world().objects[0][0]);
        assertFalse(game.world().interactiveTiles[0][0].isDestructible());
        assertNotNull(game.world().monsters[0][0]);
    }

    // Saves from before the six-heart limit could have more hearts
    @Test
    void aSaveWithEightHeartsLoadsWithSix() {
        repository.save(1, new SaveGame(1, Map.of("player",
                new SaveSection().putInt("maxLife", 16).putInt("life", 16))));

        saves.load(1);

        assertEquals(12, game.player().life().max());
        assertEquals(12, game.player().life().current());
    }

    // A save made before the world was saved: the map is as in a new game
    @Test
    void anOlderSaveWithoutTheWorldLoadsANewWorld() {
        repository.save(1, new SaveGame(1, Map.of("player", new SaveSection().putInt("coins", 5))));
        game.world().objects[0][AXE_SLOT] = null;

        saves.load(1);

        assertEquals(ItemId.AXE, game.world().objects[0][AXE_SLOT].id());
        assertEquals(5, game.player().wallet().coins());
        assertEquals(ItemId.NORMAL_SWORD, game.player().equipment().weapon().id());
    }

    // Older saves gave each weapon a slot: now they share one, and what was held is still held
    @Test
    void repeatedWeaponsOfAnOlderSaveComeTogether() {
        List<SaveSection> items = List.of("PISTOL", "AXE", "PISTOL", "AXE", "WOOD_SHIELD", "PISTOL", "BLUE_SHIELD")
                .stream()
                .map(id -> new SaveSection().putString("id", id)).toList();
        repository.save(1, new SaveGame(1, Map.of("player", new SaveSection().putSections("inventory", items)
                .putInt("weaponSlot", 3).putInt("shieldSlot", 6))));

        saves.load(1);

        PlayerUseCase loaded = game.player();
        assertEquals(List.of(3, 2, 1, 1), loaded.inventory().items().stream().map(ItemUseCase::amount).toList());
        assertEquals(ItemId.AXE, loaded.equipment().weapon().id());
        assertEquals(ItemId.BLUE_SHIELD, loaded.equipment().shield().id());
        assertSame(loaded.inventory().get(1), loaded.equipment().weapon());
    }

    @Test
    void theVestComesBackWornAndAsDamagedAsItWas() {
        BulletproofVestUseCase vest = (BulletproofVestUseCase) catalog.create(ItemId.VEST);
        player.inventory().add(vest);
        player.wear(vest);
        vest.stopShot();

        saveAndStartAgain();

        assertEquals(BulletproofVestUseCase.SHOTS - 1, player.equipment().vest().orElseThrow().shotsLeft());
    }

    @Test
    void theBootsComeBackWorn() {
        BootsUseCase bootsUseCase = (BootsUseCase) catalog.create(ItemId.BOOTS);
        player.inventory().add(bootsUseCase);
        player.wear(bootsUseCase);

        saveAndStartAgain();

        assertTrue(player.equipment().boots().isPresent());
        assertTrue(player.equipment().vest().isEmpty());
    }

    @Test
    void theHackedRobotComesBackWhereItWasAndAsDamagedAsItWas() {
        RobotUseCase robotUseCase = new RobotUseCase(game);
        robotUseCase.takeOver();
        robotUseCase.moveTo(11 * TILE + 5, 12 * TILE);
        robotUseCase.life().drain(7);
        game.world().addMonster(0, robotUseCase);

        saveAndStartAgain();

        List<EntityUseCase> allies = Arrays.stream(game.world().monsters[0])
                .filter(monster -> monster != null && monster.isOnPlayersSide()).toList();
        assertEquals(1, allies.size());
        assertEquals(11 * TILE + 5, allies.getFirst().worldX());
        assertEquals(allies.getFirst().life().max() - 7, allies.getFirst().life().current());
    }

    @Test
    void aHackedRobotIsStillOfItsModel() {
        RobotUseCase robotUseCase = RobotKindUseCase.WAR.build(game);
        robotUseCase.takeOver();
        robotUseCase.moveTo(11 * TILE, 12 * TILE);
        game.world().addMonster(0, robotUseCase);

        saveAndStartAgain();

        assertTrue(Arrays.stream(game.world().monsters[0]).anyMatch(monster -> monster instanceof RobotUseCase back
                && back.isOnPlayersSide() && back.kind() == RobotKindUseCase.WAR));
    }

    @Test
    void everythingDoneInTheWorkshopComesBackInTheBagAndOnTheFloor() {
        WeaponUseCase pistol = (WeaponUseCase) catalog.create(ItemId.PISTOL);
        pistol.tuning().setLevel(WeaponStat.RATE, 3);
        pistol.tuning().setLevel(WeaponStat.RANGE, 1);
        pistol.tuning().setSilenced(true);
        player.inventory().add(catalog.create(ItemId.PISTOL));
        player.inventory().add(pistol);
        player.equip(pistol);
        ItemUseCase left = catalog.anotherLike(pistol);
        left.moveTo(10 * TILE, 12 * TILE);
        game.world().addObject(0, left);

        saveAndStartAgain();

        assertTrue(player.weapon().isLike(pistol), "the improved one is in hand, not the plain one");
        assertTrue(Arrays.stream(game.world().objects[0]).anyMatch(item -> item != null && item.isLike(pistol)));
    }

    @Test
    void grenadesAndWhatWasExploredComeBack() {
        player.pouch().add(Ammo.GRENADE, 4);
        player.pouch().add(Ammo.MOLOTOV, 2);
        game.explored().reveal(0, new GridPoint(90, 20), 3);

        saveAndStartAgain();

        assertEquals(4, player.pouch().count(Ammo.GRENADE));
        assertEquals(2, player.pouch().count(Ammo.MOLOTOV));
        assertTrue(game.explored().isExplored(0, 91, 20));
        assertFalse(game.explored().isExplored(0, 30, 90));
    }

    @Test
    void whatWasAskedComesBack() {
        game.errands().set(ErrandId.LOST_BOOK, ErrandState.ASKED);
        game.errands().set(ErrandId.EMPTY_BOTTLES, ErrandState.DONE);

        saveAndStartAgain();

        assertEquals(ErrandState.ASKED, game.errands().state(ErrandId.LOST_BOOK));
        assertEquals(ErrandState.DONE, game.errands().state(ErrandId.EMPTY_BOTTLES));
    }

    @Test
    void aGameSavedBeforeTheVillageStillFindsItsComputers() {
        repository.save(1, new SaveGame(1, Map.of(WorldSaveUseCase.KEY, new SaveSection()
                .putInt(WorldSaveUseCase.LAYOUT, WorldSaveUseCase.CURRENT_LAYOUT).putInt(WorldSaveUseCase.MAP, 0)
                .putSections("objects", List.of()))));

        saves.load(1);

        assertTrue(Arrays.stream(game.world().objects[0]).filter(Objects::nonNull)
                .allMatch(thing -> thing.worldX() >= 100 * TILE || thing.worldY() >= 100 * TILE));
        assertTrue(Arrays.stream(game.world().objects[0]).anyMatch(Objects::nonNull), "the new land is not bare");
        assertEquals(ItemId.LAPTOP, game.world().objects[GameMap.HOUSE_WORKSHOP.ordinal()][0].id());
    }

    @Test
    void aDamagedExplorationDoesNotStopTheGameFromLoading() {
        repository.save(1, new SaveGame(1, Map.of("explored", new SaveSection()
                .putInt(WorldSaveUseCase.LAYOUT, WorldSaveUseCase.CURRENT_LAYOUT).putString("map0", "not base 64!"))));

        saves.load(1);

        assertFalse(game.explored().isExplored(0, 30, 90));
    }

    @Test
    void unknownItemsInTheSaveAreLeftOut() {
        SaveSection playerSection = new SaveSection().putSections("inventory",
                List.of(new SaveSection().putString("id", "JETPACK"), new SaveSection().putString("id", "KEY")));
        repository.save(1, new SaveGame(1, Map.of("player", playerSection)));

        saves.load(1);

        assertEquals(List.of(ItemId.KEY), game.player().inventory().items().stream().map(ItemUseCase::id).toList());
    }

    // The first saves kept only the tile: facing the computer, that tile is the computer's
    @Test
    void aSaveInsideTheComputerMovesThePlayerOut() {
        SaveSection inside = new SaveSection().putInt(WorldSaveUseCase.LAYOUT, WorldSaveUseCase.CURRENT_LAYOUT)
                .putInt("col", COMPUTER_COL).putInt("row", COMPUTER_ROW).putString("direction", "UP");
        repository.save(1, new SaveGame(1, Map.of("player", inside)));

        saves.load(1);

        PlayerUseCase loaded = game.player();
        assertEquals(COMPUTER_COL * TILE, loaded.worldX());
        assertEquals((COMPUTER_ROW + 1) * TILE, loaded.worldY());
        boolean stillInside = Arrays.stream(game.world().objects[0])
                .anyMatch(item -> item != null && item.isSolid()
                        && item.solidBoxInWorld().intersects(loaded.solidBoxInWorld()));
        assertFalse(stillInside);
    }

    // A save from the first, smaller island: its places mean nothing on the new world
    @Test
    void aSaveFromTheOldWorldStartsAtTheVillageWithANewWorld() {
        SaveSection player = new SaveSection().putInt("x", 5 * TILE).putInt("y", 5 * TILE).putInt("coins", 7);
        SaveSection world = new SaveSection().putInt("map", 0).putSections("objects", List.of());
        repository.save(1, new SaveGame(1, Map.of("player", player, "world", world)));

        saves.load(1);

        GameContextUseCase fresh = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12)));
        assertEquals(fresh.player().worldX(), game.player().worldX());
        assertEquals(fresh.player().worldY(), game.player().worldY());
        assertEquals(ItemId.AXE, game.world().objects[0][AXE_SLOT].id());
        assertEquals(7, game.player().wallet().coins());
    }

    // Saved in a place that is now water or a wall: back to the start
    @Test
    void aSaveOnASolidTileStartsAtTheVillage() {
        int[][] layout = new int[120][120];
        layout[5][5] = 1;
        game.tileMap().setLayout(0, layout);
        game.tileMap().setSolid(1, true);
        SaveSection player = new SaveSection().putInt(WorldSaveUseCase.LAYOUT, WorldSaveUseCase.CURRENT_LAYOUT)
                .putInt("x", 5 * TILE).putInt("y", 5 * TILE);
        repository.save(1, new SaveGame(1, Map.of("player", player)));

        saves.load(1);

        assertEquals(49 * TILE, game.player().worldX());
        assertEquals(55 * TILE, game.player().worldY());
    }

    @Test
    void theTruckIsWhereItWasLeftWithThePartsItHad() {
        game.truck().fit(CarPart.WHEEL);
        TruckState.Parking place = new TruckState.Parking(700, 900, Direction.UP);
        game.truck().park(place);

        saves.save(1);
        game.truck().clear();
        saves.load(1);

        assertEquals(1, game.truck().fitted(CarPart.WHEEL));
        assertEquals(1, game.truck().missing(CarPart.ENGINE));
        assertEquals(place, game.truck().parking().orElseThrow());
    }
}
