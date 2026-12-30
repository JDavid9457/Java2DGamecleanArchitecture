package domain.usecase.save;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import domain.contracts.WorldToSave;
import domain.model.character.CharacterProgress;
import domain.model.character.CoreStats;
import domain.model.character.Experience;
import domain.model.character.Gauge;
import domain.model.character.Hunger;
import domain.model.game.Ammo;
import domain.model.game.ItemId;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.model.save.SaveSection;
import domain.model.save.Saveable;
import domain.usecase.entity.Equipment;
import domain.usecase.entity.Player;
import domain.usecase.item.Boots;
import domain.usecase.item.BulletproofVest;
import domain.usecase.item.Item;
import domain.usecase.item.ItemBag;
import domain.usecase.item.ItemCatalog;
import domain.usecase.item.Shield;
import domain.usecase.item.Weapon;
import domain.usecase.rules.StandardLevelingRules;

/**
 * The player's part of a saved game: where they stand, their stats, coins,
 * inventory and what they hold. Values missing from an older save keep the
 * values of a new game.
 */
public class PlayerSave implements Saveable {

    /** Also read by the list of saved games. */
    public static final String KEY = "player";
    // Exact position in world pixels (since the first saves, that only kept the tile)
    private static final String X = "x";
    private static final String Y = "y";
    private static final String COL = "col";
    private static final String ROW = "row";
    // Tiles the player is moved back at most if they load inside something solid
    private static final int MAX_STEPS_BACK = 3;
    private static final String DIRECTION = "direction";
    /** Also read by the list of saved games. */
    public static final String LEVEL = "level";
    private static final String EXP = "exp";
    private static final String NEXT_LEVEL_EXP = "nextLevelExp";
    private static final String STRENGTH = "strength";
    private static final String DEXTERITY = "dexterity";
    private static final String LIFE = "life";
    private static final String MAX_LIFE = "maxLife";
    private static final String MANA = "mana";
    private static final String MAX_MANA = "maxMana";
    private static final String COINS = "coins";
    private static final String INVENTORY = "inventory";
    private static final String AMOUNT = "amount";
    private static final String ITEM_ID = "id";
    private static final String WEAPON_SLOT = "weaponSlot";
    private static final String SHIELD_SLOT = "shieldSlot";
    private static final String VEST_SLOT = "vestSlot";
    private static final String BOOTS_SLOT = "bootsSlot";
    private static final String VEST_SHOTS = "vestShots";
    private static final String HUNGER = "hunger";
    private static final int NONE = -1;

    private final WorldToSave game;
    private final ItemCatalog catalog;

    /**
     * @throws NullPointerException if an argument is null
     */
    public PlayerSave(WorldToSave game, ItemCatalog catalog) {
        this.game = Objects.requireNonNull(game, "game");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public void writeTo(SaveSection out) {
        Player player = game.player();
        out.putInt(WorldSave.LAYOUT, WorldSave.CURRENT_LAYOUT);
        out.putInt(X, player.worldX()).putInt(Y, player.worldY()).putString(DIRECTION, player.direction().name());
        Experience experience = player.growth().progress().experience();
        CoreStats stats = player.growth().progress().stats();
        out.putInt(LEVEL, experience.level()).putInt(EXP, experience.exp())
                .putInt(NEXT_LEVEL_EXP, experience.nextLevelExp())
                .putInt(STRENGTH, stats.strength()).putInt(DEXTERITY, stats.dexterity());
        writeGauge(out, player.life(), LIFE, MAX_LIFE);
        writeGauge(out, player.mana(), MANA, MAX_MANA);
        out.putInt(COINS, player.wallet().coins()).putInt(HUNGER, player.hunger().waited());
        for (Ammo kind : Ammo.values()) {
            out.putInt(keyOf(kind), player.pouch().count(kind));
        }
        writeInventory(out, player);
    }

    @Override
    public void readFrom(SaveSection in) {
        Player player = game.player();
        // The defaults take the player to the world map: back to the one that was saved
        int map = game.world().currentMap();
        player.setDefaultValues();
        game.world().goToMap(map);
        if (WorldSave.isCurrentLayout(in)) {
            readPosition(in, player);
        }
        player.growth().setProgress(progressOf(in, player));
        readLife(in, player.life());
        readGauge(in, player.mana(), MANA, MAX_MANA);
        player.setCoins(in.getInt(COINS, player.wallet().coins()));
        player.hunger().restore(in.getInt(HUNGER, Hunger.SATISFIED));
        for (Ammo kind : Ammo.values()) {
            player.pouch().add(kind, Math.max(0, in.getInt(keyOf(kind), 0)));
        }
        readInventory(in, player);
    }

    // The names in the file: they must never change, or old saves lose what they carried
    private static String keyOf(Ammo kind) {
        return switch (kind) {
            case STONE -> "stones";
            case BOTTLE -> "bottles";
            case BULLET -> "bullets";
            case BATTERY -> "batteries";
            case GRENADE -> "grenades";
            case MOLOTOV -> "molotovs";
            case SHELL -> "shells";
            case HOLLOW_POINT -> "hollowPoints";
            case INCENDIARY -> "incendiaries";
            case EXPLOSIVE -> "explosives";
            case SHOCK -> "shocks";
        };
    }

    // Older saves only have the tile: the player may then be inside what they were facing
    private void readPosition(SaveSection in, Player player) {
        int tile = game.dimensions().tileSize();
        player.moveTo(in.getInt(X, in.getInt(COL, player.worldX() / tile) * tile),
                in.getInt(Y, in.getInt(ROW, player.worldY() / tile) * tile));
        player.face(directionOf(in.getString(DIRECTION, Direction.DOWN.name())));
        for (int step = 0; step < MAX_STEPS_BACK && insideSolidObject(player); step++) {
            player.moveBy(-player.direction().dx() * tile, -player.direction().dy() * tile);
        }
        // In the water, in a wall or outside the map: back to where a new game starts
        if (onSolidTile(player)) {
            player.setDefaultPositions();
        }
    }

    private boolean onSolidTile(Player player) {
        Box box = player.solidBoxInWorld();
        int tile = game.dimensions().tileSize();
        int map = game.world().currentMap();
        int right = box.x() + box.width() - 1;
        int bottom = box.y() + box.height() - 1;
        return game.tileMap().isSolid(map, Math.floorDiv(box.x(), tile), Math.floorDiv(box.y(), tile))
                || game.tileMap().isSolid(map, Math.floorDiv(right, tile), Math.floorDiv(box.y(), tile))
                || game.tileMap().isSolid(map, Math.floorDiv(box.x(), tile), Math.floorDiv(bottom, tile))
                || game.tileMap().isSolid(map, Math.floorDiv(right, tile), Math.floorDiv(bottom, tile));
    }

    // Objects of the map the player is on; the world is read before the player when loading
    private boolean insideSolidObject(Player player) {
        for (Item item : game.world().objectsHere()) {
            if (item != null && item.isSolid() && item.solidBoxInWorld().intersects(player.solidBoxInWorld())) {
                return true;
            }
        }
        return false;
    }

    private static void writeGauge(SaveSection out, Gauge gauge, String current, String max) {
        out.putInt(current, gauge.current()).putInt(max, gauge.max());
    }

    // The maximum first, then take away what was missing
    // Saves from before the six-heart limit may have more: they get six
    private static void readLife(SaveSection in, Gauge life) {
        int max = Math.min(StandardLevelingRules.MAX_LIFE, in.getInt(MAX_LIFE, life.max()));
        life.resetTo(max);
        life.drain(max - Math.clamp(in.getInt(LIFE, max), 0, max));
    }

    private static void readGauge(SaveSection in, Gauge gauge, String current, String max) {
        gauge.resetTo(in.getInt(max, gauge.max()));
        gauge.drain(gauge.max() - Math.clamp(in.getInt(current, gauge.max()), 0, gauge.max()));
    }

    // What the save does not have stays as it is now
    private static CharacterProgress progressOf(SaveSection in, Player player) {
        Experience now = player.growth().progress().experience();
        CoreStats stats = player.growth().progress().stats();
        Experience experience = new Experience(in.getInt(LEVEL, now.level()), in.getInt(EXP, now.exp()),
                in.getInt(NEXT_LEVEL_EXP, now.nextLevelExp()));
        CoreStats readStats = new CoreStats(
                Math.min(StandardLevelingRules.MAX_LIFE, in.getInt(MAX_LIFE, player.life().max())),
                in.getInt(STRENGTH, stats.strength()), in.getInt(DEXTERITY, stats.dexterity()));
        return new CharacterProgress(experience, readStats);
    }

    // Items by their stable id; what is held is saved as its place in the inventory
    private static void writeInventory(SaveSection out, Player player) {
        List<SaveSection> items = new ArrayList<>();
        for (Item item : player.inventory().items()) {
            SaveSection entry = new SaveSection().putString(ITEM_ID, item.id().name()).putInt(AMOUNT, item.amount());
            ItemDetails.write(entry, item);
            items.add(entry);
        }
        Equipment used = player.equipment();
        out.putSections(INVENTORY, items).putInt(WEAPON_SLOT, slotOf(player, used.weapon()))
                .putInt(SHIELD_SLOT, slotOf(player, used.shield()))
                .putInt(VEST_SLOT, slotOf(player, used.vest().orElse(null)))
                .putInt(BOOTS_SLOT, slotOf(player, used.boots().orElse(null)));
        player.equipment().vest().ifPresent(vest -> out.putInt(VEST_SHOTS, vest.shotsLeft()));
    }

    private static int slotOf(Player player, Item item) {
        return item == null ? NONE : player.inventory().items().indexOf(item);
    }

    // An older save without an inventory keeps the one of a new game
    private void readInventory(SaveSection in, Player player) {
        List<SaveSection> saved = in.getSections(INVENTORY);
        if (saved.isEmpty() && !in.has(INVENTORY)) {
            player.belongings().setItems();
            return;
        }
        player.inventory().clear();
        // What is held is always in the bag: held nowhere, the hands were empty
        if (in.getInt(WEAPON_SLOT, 0) == NONE) {
            player.belongings().disarm();
        }
        for (SaveSection entry : saved) {
            ItemIds.parse(entry.getString(ITEM_ID, "")).ifPresent(id -> addIfRoom(player, itemOf(entry, id),
                    entry.getInt(AMOUNT, 1)));
        }
        for (String slot : List.of(WEAPON_SLOT, SHIELD_SLOT, VEST_SLOT, BOOTS_SLOT)) {
            carriedFrom(player, saved, in.getInt(slot, NONE)).ifPresent(item -> putOn(player, item));
        }
        player.equipment().vest().ifPresent(vest -> vest.setShotsLeft(in.getInt(VEST_SHOTS, BulletproofVest.SHOTS)));
    }

    private Item itemOf(SaveSection entry, ItemId id) {
        Item item = catalog.create(id);
        ItemDetails.read(entry, item);
        return item;
    }

    private static void addIfRoom(Player player, Item item, int amount) {
        item.setAmount(Math.clamp(amount, 1, ItemBag.MOST_IN_A_SLOT));
        if (ItemBag.hasRoomFor(player.inventory(), item)) {
            ItemBag.store(player.inventory(), item);
        }
    }

    // By its id, not by its place: in older saves alike items had a slot each, and now they share one
    private Optional<Item> carriedFrom(Player player, List<SaveSection> saved, int slot) {
        if (slot < 0 || slot >= saved.size()) {
            return Optional.empty();
        }
        SaveSection entry = saved.get(slot);
        return ItemIds.parse(entry.getString(ITEM_ID, "")).map(id -> itemOf(entry, id)).flatMap(held -> player.inventory().items()
                .stream().filter(held::isLike).findFirst());
    }

    private static void putOn(Player player, Item item) {
        if (item instanceof Weapon weapon) {
            player.equip(weapon);
        } else if (item instanceof Shield shield) {
            player.equip(shield);
        } else if (item instanceof BulletproofVest vest) {
            player.wear(vest);
        } else if (item instanceof Boots boots) {
            player.equipment().wear(boots);
        }
    }

    private static Direction directionOf(String name) {
        for (Direction direction : Direction.values()) {
            if (direction.name().equals(name)) {
                return direction;
            }
        }
        return Direction.DOWN;
    }
}
