package domain.usecase.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.game.ItemId;
import domain.model.geometry.Direction;
import domain.model.save.SaveGame;
import domain.model.save.SaveSection;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.item.Item;
import domain.usecase.item.ItemCatalog;
import domain.usecase.item.Shield;
import domain.usecase.item.Weapon;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** A real game saved, changed and loaded back: what the player sees must be the same. */
class SaveRoundTripTest {

    private static final int TILE = 48;

    private final GameContext game = FakePorts.game(new GameDimensions(TILE, new GridSize(20, 12), new GridSize(50, 50)));
    private final ItemCatalog catalog = new ItemCatalog(game);
    private final MemorySaveGames repository = new MemorySaveGames();
    private final SaveGameUseCase saves = new SaveGameUseCase(repository, slot -> { },
            List.of(new WorldSave(game, catalog), new PlayerSave(game, catalog)), Clock.systemDefaultZone());
    private Player player;

    @BeforeEach
    void playABit() {
        game.placeAllEntities();
        player = game.player();
        // Not on the edge of a tile: the exact position must come back
        player.worldX = 10 * TILE + 7;
        player.worldY = 12 * TILE + 32;
        player.direction = Direction.LEFT;
        player.setCoins(77);
        player.life().drain(2);
        player.mana().drain(1);
        // Took the axe (first object of the world), equipped it and the blue shield, bought a potion
        Item axe = game.world.objects[0][0];
        game.world.objects[0][0] = null;
        player.inventory().add(axe);
        player.inventory().add(catalog.create(ItemId.BLUE_SHIELD));
        player.inventory().add(catalog.create(ItemId.RED_POTION));
        player.equip((Weapon) axe);
        player.equip((Shield) player.inventory().get(4));
        // Cut the first dry tree
        game.world.interactiveTiles[0][0] = game.world.interactiveTiles[0][0].getDestroyedForm();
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

        assertEquals(10 * TILE + 7, player.worldX);
        assertEquals(12 * TILE + 32, player.worldY);
        assertEquals(Direction.LEFT, player.direction);
        assertEquals(77, player.wallet().coins());
        assertEquals(life, player.life().current());
        assertEquals(mana, player.mana().current());
    }

    @Test
    void theInventoryAndWhatIsHeldComeBack() {
        saveAndStartAgain();

        List<ItemId> ids = player.inventory().items().stream().map(Item::id).toList();
        assertEquals(List.of(ItemId.NORMAL_SWORD, ItemId.WOOD_SHIELD, ItemId.KEY, ItemId.AXE, ItemId.BLUE_SHIELD,
                ItemId.RED_POTION), ids);
        assertSame(player.inventory().get(3), player.equipment().weapon());
        assertSame(player.inventory().get(4), player.equipment().shield());
        assertEquals(player.calculateAttack(), player.attack());
    }

    @Test
    void takenItemsAndCutTreesStayThatWay() {
        saveAndStartAgain();

        long axesOnTheMap = Arrays.stream(game.world.objects[0])
                .filter(item -> item != null && item.id() == ItemId.AXE).count();
        assertEquals(0, axesOnTheMap);
        assertNotNull(game.world.objects[0][0]);
        assertFalse(game.world.interactiveTiles[0][0].destructible);
        assertNotNull(game.world.monsters[0][0]);
    }

    // A save made before the world was saved: the map is as in a new game
    @Test
    void anOlderSaveWithoutTheWorldLoadsANewWorld() {
        repository.save(1, new SaveGame(1, Map.of("player", new SaveSection().putInt("coins", 5))));
        game.world.objects[0][0] = null;

        saves.load(1);

        assertEquals(ItemId.AXE, game.world.objects[0][0].id());
        assertEquals(5, game.player().wallet().coins());
        assertEquals(ItemId.NORMAL_SWORD, game.player().equipment().weapon().id());
    }

    @Test
    void unknownItemsInTheSaveAreLeftOut() {
        SaveSection playerSection = new SaveSection().putSections("inventory",
                List.of(new SaveSection().putString("id", "LASER_GUN"), new SaveSection().putString("id", "KEY")));
        repository.save(1, new SaveGame(1, Map.of("player", playerSection)));

        saves.load(1);

        assertEquals(List.of(ItemId.KEY), game.player().inventory().items().stream().map(Item::id).toList());
    }

    // The first saves kept only the tile: facing the computer, that tile is the computer's
    @Test
    void anOlderSaveInsideTheComputerMovesThePlayerOut() {
        SaveSection old = new SaveSection().putInt("col", 25).putInt("row", 19).putString("direction", "UP");
        repository.save(1, new SaveGame(1, Map.of("player", old)));

        saves.load(1);

        Player loaded = game.player();
        assertEquals(25 * TILE, loaded.worldX);
        assertEquals(20 * TILE, loaded.worldY);
        boolean inside = Arrays.stream(game.world.objects[0])
                .anyMatch(item -> item != null && item.collision
                        && item.solidBoxInWorld().intersects(loaded.solidBoxInWorld()));
        assertFalse(inside);
    }
}
