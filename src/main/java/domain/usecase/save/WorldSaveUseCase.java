package domain.usecase.save;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import domain.usecase.save.gateway.WorldToSave;
import domain.model.game.GameMap;
import domain.model.save.SaveSection;
import domain.model.save.gateway.Saveable;
import domain.usecase.item.ItemBagUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.tile.InteractiveTileUseCase;
import domain.usecase.world.WorldUseCase;

/**
 * The world's part of a saved game: the map the player is on, the items
 * still lying on every map (so taken ones and opened doors stay gone) and
 * the trees already cut. NPCs and monsters are not saved: they come back
 * when a game is loaded.
 * <p>
 * A save made on an older drawing of the world ({@link #LAYOUT}) keeps
 * nothing of the world: places from another map would put things in the water.
 */
public class WorldSaveUseCase implements Saveable {

    /** Also read by the list of saved games. */
    public static final String KEY = "world";
    /** Also read by the list of saved games. */
    public static final String MAP = "map";
    /** Also written by the player's part: which drawing of the world the save was made on. */
    public static final String LAYOUT = "layout";
    /** The world as it is drawn now; 1 was the first 50x50 island. */
    public static final int CURRENT_LAYOUT = 2;
    // Saves made before the layout was written
    private static final int FIRST_LAYOUT = 1;
    // How many maps the game had when it was saved, and how many before that was written
    private static final String MAPS = "maps";
    private static final int FIRST_MAPS = 2;
    // The world grew to the east and to the south; what was there stayed where it was
    private static final String SIDE = "side";
    private static final int FIRST_SIDE = 100;
    private static final int GROWN = 156;
    private static final String OBJECTS = "objects";
    private static final String BROKEN_TILES = "brokenTiles";
    private static final String ITEM_ID = "id";
    private static final String AMOUNT = "amount";
    private static final String COL = "col";
    private static final String ROW = "row";

    private final WorldToSave game;
    private final ItemCatalogUseCase catalog;

    /**
     * @throws NullPointerException if an argument is null
     */
    public WorldSaveUseCase(WorldToSave game, ItemCatalogUseCase catalog) {
        this.game = Objects.requireNonNull(game, "game");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public void writeTo(SaveSection out) {
        out.putInt(LAYOUT, CURRENT_LAYOUT);
        out.putInt(MAP, game.world().currentMap());
        out.putInt(MAPS, GameMap.values().length);
        out.putInt(SIDE, GROWN);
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
        if (!isCurrentLayout(in)) {
            game.world().goToMap(0);
            return;
        }
        game.world().goToMap(Math.clamp(in.getInt(MAP, 0), 0, WorldUseCase.MAX_MAPS - 1));
        if (in.has(OBJECTS)) {
            List<ItemUseCase> newLand = beyond(in.getInt(SIDE, FIRST_SIDE));
            restoreObjects(in.getSections(OBJECTS), Math.clamp(in.getInt(MAPS, FIRST_MAPS), 0, WorldUseCase.MAX_MAPS));
            newLand.forEach(thing -> game.world().addObject(GameMap.WORLD.ordinal(), thing));
        }
        in.getSections(BROKEN_TILES).forEach(this::breakTile);
    }

    /**
     * @param in a part of a save, not null
     * @return true if it was saved on the world as it is drawn now
     */
    public static boolean isCurrentLayout(SaveSection in) {
        return in.getInt(LAYOUT, FIRST_LAYOUT) == CURRENT_LAYOUT;
    }

    private List<SaveSection> savedObjects() {
        List<SaveSection> saved = new ArrayList<>();
        for (int map = 0; map < WorldUseCase.MAX_MAPS; map++) {
            for (ItemUseCase itemUseCase : game.world().objects[map]) {
                if (itemUseCase != null) {
                    SaveSection entry = place(map, itemUseCase.worldX(), itemUseCase.worldY()).putString(ITEM_ID,
                            itemUseCase.id().name())
                            .putInt(AMOUNT, itemUseCase.amount());
                    ItemDetailsUseCase.write(entry, itemUseCase);
                    saved.add(entry);
                }
            }
        }
        return saved;
    }

    // Only trees that were cut: the rest are placed again as in a new game
    private List<SaveSection> brokenTiles() {
        List<SaveSection> saved = new ArrayList<>();
        for (int map = 0; map < WorldUseCase.MAX_MAPS; map++) {
            for (InteractiveTileUseCase tile : game.world().interactiveTiles[map]) {
                if (tile != null && !tile.isDestructible()) {
                    saved.add(place(map, tile.worldX(), tile.worldY()));
                }
            }
        }
        return saved;
    }

    private SaveSection place(int map, int worldX, int worldY) {
        int tile = game.dimensions().tileSize();
        return new SaveSection().putInt(MAP, map).putInt(COL, worldX / tile).putInt(ROW, worldY / tile);
    }

    // What a new game has on the land that did not exist when it was saved
    private List<ItemUseCase> beyond(int side) {
        int edge = side * game.dimensions().tileSize();
        return side >= GROWN ? List.of() : Arrays.stream(game.world().objects[GameMap.WORLD.ordinal()])
                .filter(thing -> thing != null && (thing.worldX() >= edge || thing.worldY() >= edge)).toList();
    }

    // The maps that did not exist when it was saved keep what they have at the start
    private void restoreObjects(List<SaveSection> saved, int maps) {
        for (int map = 0; map < maps; map++) {
            Arrays.fill(game.world().objects[map], null);
        }
        for (SaveSection entry : saved) {
            ItemIdsUseCase.parse(entry.getString(ITEM_ID, "")).ifPresent(id -> putObject(entry, catalog.create(id)));
        }
    }

    // In the first free place of its map; entries that do not fit are left out
    private void putObject(SaveSection entry, ItemUseCase itemUseCase) {
        int map = entry.getInt(MAP, -1);
        if (map < 0 || map >= WorldUseCase.MAX_MAPS) {
            return;
        }
        ItemUseCase[] objects = game.world().objects[map];
        for (int i = 0; i < objects.length; i++) {
            if (objects[i] == null) {
                objects[i] = at(itemUseCase, entry);
                return;
            }
        }
    }

    // The tile at that place of that map is replaced by what it turns into when broken
    private void breakTile(SaveSection entry) {
        int map = entry.getInt(MAP, -1);
        if (map < 0 || map >= WorldUseCase.MAX_MAPS) {
            return;
        }
        InteractiveTileUseCase[] tiles = game.world().interactiveTiles[map];
        for (int i = 0; i < tiles.length; i++) {
            if (isAt(tiles[i], entry) && tiles[i].getDestroyedForm() != null) {
                tiles[i] = tiles[i].getDestroyedForm();
                return;
            }
        }
    }

    private boolean isAt(InteractiveTileUseCase tile, SaveSection entry) {
        int size = game.dimensions().tileSize();
        return tile != null && tile.worldX() / size == entry.getInt(COL, -1)
                && tile.worldY() / size == entry.getInt(ROW, -1);
    }

    private ItemUseCase at(ItemUseCase itemUseCase, SaveSection entry) {
        int tile = game.dimensions().tileSize();
        itemUseCase.moveTo(entry.getInt(COL, 0) * tile, entry.getInt(ROW, 0) * tile);
        ItemDetailsUseCase.read(entry, itemUseCase);
        itemUseCase.setAmount(Math.clamp(entry.getInt(AMOUNT, 1), 1, ItemBagUseCase.MOST_IN_A_SLOT));
        return itemUseCase;
    }
}
