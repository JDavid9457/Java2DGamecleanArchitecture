package domain.usecase.save;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import domain.model.save.SaveSection;
import domain.usecase.GameContext;
import domain.usecase.item.Item;
import domain.usecase.item.ItemCatalog;
import domain.usecase.tile.InteractiveTile;
import domain.usecase.world.World;

/**
 * The world's part of a saved game: the map the player is on, the items
 * still lying on every map (so taken ones and opened doors stay gone) and
 * the trees already cut. NPCs and monsters are not saved: they come back
 * when a game is loaded.
 */
public class WorldSave implements Saveable {

    /** Also read by the list of saved games. */
    public static final String KEY = "world";
    /** Also read by the list of saved games. */
    public static final String MAP = "map";
    private static final String OBJECTS = "objects";
    private static final String BROKEN_TILES = "brokenTiles";
    private static final String ITEM_ID = "id";
    private static final String COL = "col";
    private static final String ROW = "row";

    private final GameContext game;
    private final ItemCatalog catalog;

    /**
     * @throws NullPointerException if an argument is null
     */
    public WorldSave(GameContext game, ItemCatalog catalog) {
        this.game = Objects.requireNonNull(game, "game");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public void writeTo(SaveSection out) {
        out.putInt(MAP, game.world.currentMap);
        out.putSections(OBJECTS, savedObjects());
        out.putSections(BROKEN_TILES, brokenTiles());
    }

    /**
     * Everything is placed as in a new game, then the saved changes are
     * applied. An older save without objects keeps those of a new game.
     */
    @Override
    public void readFrom(SaveSection in) {
        game.placeAllEntities();
        game.world.currentMap = Math.clamp(in.getInt(MAP, 0), 0, World.MAX_MAPS - 1);
        if (in.has(OBJECTS)) {
            restoreObjects(in.getSections(OBJECTS));
        }
        in.getSections(BROKEN_TILES).forEach(this::breakTile);
    }

    private List<SaveSection> savedObjects() {
        List<SaveSection> saved = new ArrayList<>();
        for (int map = 0; map < World.MAX_MAPS; map++) {
            for (Item item : game.world.objects[map]) {
                if (item != null) {
                    saved.add(place(map, item.worldX, item.worldY).putString(ITEM_ID, item.id().name()));
                }
            }
        }
        return saved;
    }

    // Only trees that were cut: the rest are placed again as in a new game
    private List<SaveSection> brokenTiles() {
        List<SaveSection> saved = new ArrayList<>();
        for (int map = 0; map < World.MAX_MAPS; map++) {
            for (InteractiveTile tile : game.world.interactiveTiles[map]) {
                if (tile != null && !tile.destructible) {
                    saved.add(place(map, tile.worldX, tile.worldY));
                }
            }
        }
        return saved;
    }

    private SaveSection place(int map, int worldX, int worldY) {
        int tile = game.dimensions.tileSize();
        return new SaveSection().putInt(MAP, map).putInt(COL, worldX / tile).putInt(ROW, worldY / tile);
    }

    private void restoreObjects(List<SaveSection> saved) {
        for (Item[] objects : game.world.objects) {
            Arrays.fill(objects, null);
        }
        for (SaveSection entry : saved) {
            ItemIds.parse(entry.getString(ITEM_ID, "")).ifPresent(id -> putObject(entry, catalog.create(id)));
        }
    }

    // In the first free place of its map; entries that do not fit are left out
    private void putObject(SaveSection entry, Item item) {
        int map = entry.getInt(MAP, -1);
        if (map < 0 || map >= World.MAX_MAPS) {
            return;
        }
        Item[] objects = game.world.objects[map];
        for (int i = 0; i < objects.length; i++) {
            if (objects[i] == null) {
                objects[i] = at(item, entry);
                return;
            }
        }
    }

    // The tile at that place of that map is replaced by what it turns into when broken
    private void breakTile(SaveSection entry) {
        int map = entry.getInt(MAP, -1);
        if (map < 0 || map >= World.MAX_MAPS) {
            return;
        }
        InteractiveTile[] tiles = game.world.interactiveTiles[map];
        for (int i = 0; i < tiles.length; i++) {
            if (isAt(tiles[i], entry) && tiles[i].getDestroyedForm() != null) {
                tiles[i] = tiles[i].getDestroyedForm();
                return;
            }
        }
    }

    private boolean isAt(InteractiveTile tile, SaveSection entry) {
        int size = game.dimensions.tileSize();
        return tile != null && tile.worldX / size == entry.getInt(COL, -1) && tile.worldY / size == entry.getInt(ROW, -1);
    }

    private Item at(Item item, SaveSection entry) {
        int tile = game.dimensions.tileSize();
        item.worldX = entry.getInt(COL, 0) * tile;
        item.worldY = entry.getInt(ROW, 0) * tile;
        return item;
    }
}
