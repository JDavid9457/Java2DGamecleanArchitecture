package domain.usecase.save;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import domain.model.character.CharacterProgress;
import domain.model.character.CoreStats;
import domain.model.character.Experience;
import domain.model.character.Gauge;
import domain.model.geometry.Direction;
import domain.model.save.SaveSection;
import domain.usecase.GameContext;
import domain.usecase.entity.Player;
import domain.usecase.item.Item;
import domain.usecase.item.ItemCatalog;
import domain.usecase.item.Shield;
import domain.usecase.item.Weapon;

/**
 * The player's part of a saved game: where they stand, their stats, coins,
 * inventory and what they hold. Values missing from an older save keep the
 * values of a new game.
 */
public class PlayerSave implements Saveable {

    /** Also read by the list of saved games. */
    public static final String KEY = "player";
    private static final String COL = "col";
    private static final String ROW = "row";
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
    private static final String ITEM_ID = "id";
    private static final String WEAPON_SLOT = "weaponSlot";
    private static final String SHIELD_SLOT = "shieldSlot";
    private static final int NONE = -1;

    private final GameContext game;
    private final ItemCatalog catalog;

    /**
     * @throws NullPointerException if an argument is null
     */
    public PlayerSave(GameContext game, ItemCatalog catalog) {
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
        int tile = game.dimensions.tileSize();
        out.putInt(COL, player.worldX / tile).putInt(ROW, player.worldY / tile)
                .putString(DIRECTION, player.direction.name());
        out.putInt(LEVEL, player.level).putInt(EXP, player.exp).putInt(NEXT_LEVEL_EXP, player.nextLevelExp)
                .putInt(STRENGTH, player.strength).putInt(DEXTERITY, player.dexterity);
        writeGauge(out, player.life(), LIFE, MAX_LIFE);
        writeGauge(out, player.mana(), MANA, MAX_MANA);
        out.putInt(COINS, player.wallet().coins());
        writeInventory(out, player);
    }

    @Override
    public void readFrom(SaveSection in) {
        Player player = game.player();
        player.setDefaultValues();
        int tile = game.dimensions.tileSize();
        player.worldX = in.getInt(COL, player.worldX / tile) * tile;
        player.worldY = in.getInt(ROW, player.worldY / tile) * tile;
        player.direction = directionOf(in.getString(DIRECTION, Direction.DOWN.name()));
        player.setProgress(progressOf(in, player));
        readGauge(in, player.life(), LIFE, MAX_LIFE);
        readGauge(in, player.mana(), MANA, MAX_MANA);
        player.setCoins(in.getInt(COINS, player.wallet().coins()));
        readInventory(in, player);
    }

    private static void writeGauge(SaveSection out, Gauge gauge, String current, String max) {
        out.putInt(current, gauge.current()).putInt(max, gauge.max());
    }

    // The maximum first, then take away what was missing
    private static void readGauge(SaveSection in, Gauge gauge, String current, String max) {
        gauge.resetTo(in.getInt(max, gauge.max()));
        gauge.drain(gauge.max() - Math.clamp(in.getInt(current, gauge.max()), 0, gauge.max()));
    }

    private static CharacterProgress progressOf(SaveSection in, Player player) {
        Experience experience = new Experience(in.getInt(LEVEL, player.level), in.getInt(EXP, player.exp),
                in.getInt(NEXT_LEVEL_EXP, player.nextLevelExp));
        CoreStats stats = new CoreStats(in.getInt(MAX_LIFE, player.life().max()),
                in.getInt(STRENGTH, player.strength), in.getInt(DEXTERITY, player.dexterity));
        return new CharacterProgress(experience, stats);
    }

    // Items by their stable id; what is held is saved as its place in the inventory
    private static void writeInventory(SaveSection out, Player player) {
        List<SaveSection> items = new ArrayList<>();
        int weaponSlot = NONE;
        int shieldSlot = NONE;
        for (Item item : player.inventory().items()) {
            if (item == player.equipment().weapon()) {
                weaponSlot = items.size();
            } else if (item == player.equipment().shield()) {
                shieldSlot = items.size();
            }
            items.add(new SaveSection().putString(ITEM_ID, item.id().name()));
        }
        out.putSections(INVENTORY, items).putInt(WEAPON_SLOT, weaponSlot).putInt(SHIELD_SLOT, shieldSlot);
    }

    // An older save without an inventory keeps the one of a new game
    private void readInventory(SaveSection in, Player player) {
        List<SaveSection> saved = in.getSections(INVENTORY);
        if (saved.isEmpty()) {
            player.setItems();
            return;
        }
        player.inventory().clear();
        for (SaveSection entry : saved) {
            ItemIds.parse(entry.getString(ITEM_ID, "")).ifPresent(id -> addIfRoom(player, catalog.create(id)));
        }
        equipSlot(player, in.getInt(WEAPON_SLOT, NONE));
        equipSlot(player, in.getInt(SHIELD_SLOT, NONE));
    }

    private static void addIfRoom(Player player, Item item) {
        if (!player.inventory().isFull()) {
            player.inventory().add(item);
        }
    }

    private static void equipSlot(Player player, int slot) {
        if (!player.inventory().hasItemAt(slot)) {
            return;
        }
        Item item = player.inventory().get(slot);
        if (item instanceof Weapon weapon) {
            player.equip(weapon);
        } else if (item instanceof Shield shield) {
            player.equip(shield);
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
