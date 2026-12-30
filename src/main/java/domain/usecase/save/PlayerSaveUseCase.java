package domain.usecase.save;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import domain.usecase.save.gateway.WorldToSave;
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
import domain.model.save.gateway.Saveable;
import domain.usecase.entity.EquipmentUseCase;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.BootsUseCase;
import domain.usecase.item.BulletproofVestUseCase;
import domain.usecase.item.ItemBagUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.ShieldUseCase;
import domain.usecase.item.WeaponUseCase;
import domain.usecase.rules.StandardLevelingRulesUseCase;

/**
 * The player's part of a saved game: where they stand, their stats, coins,
 * inventory and what they hold. Values missing from an older save keep the
 * values of a new game.
 */
public class PlayerSaveUseCase implements Saveable {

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
    private final ItemCatalogUseCase catalog;

    /**
     * @throws NullPointerException if an argument is null
     */
    public PlayerSaveUseCase(WorldToSave game, ItemCatalogUseCase catalog) {
        this.game = Objects.requireNonNull(game, "game");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public void writeTo(SaveSection out) {
        PlayerUseCase playerUseCase = game.player();
        out.putInt(WorldSaveUseCase.LAYOUT, WorldSaveUseCase.CURRENT_LAYOUT);
        out.putInt(X, playerUseCase.worldX()).putInt(Y, playerUseCase.worldY()).putString(DIRECTION, playerUseCase
                .direction().name());
        Experience experience = playerUseCase.growth().progress().experience();
        CoreStats stats = playerUseCase.growth().progress().stats();
        out.putInt(LEVEL, experience.level()).putInt(EXP, experience.exp())
                .putInt(NEXT_LEVEL_EXP, experience.nextLevelExp())
                .putInt(STRENGTH, stats.strength()).putInt(DEXTERITY, stats.dexterity());
        writeGauge(out, playerUseCase.life(), LIFE, MAX_LIFE);
        writeGauge(out, playerUseCase.mana(), MANA, MAX_MANA);
        out.putInt(COINS, playerUseCase.wallet().coins()).putInt(HUNGER, playerUseCase.hunger().waited());
        for (Ammo kind : Ammo.values()) {
            out.putInt(keyOf(kind), playerUseCase.pouch().count(kind));
        }
        writeInventory(out, playerUseCase);
    }

    @Override
    public void readFrom(SaveSection in) {
        PlayerUseCase playerUseCase = game.player();
        // The defaults take the player to the world map: back to the one that was saved
        int map = game.world().currentMap();
        playerUseCase.setDefaultValues();
        game.world().goToMap(map);
        if (WorldSaveUseCase.isCurrentLayout(in)) {
            readPosition(in, playerUseCase);
        }
        playerUseCase.growth().setProgress(progressOf(in, playerUseCase));
        readLife(in, playerUseCase.life());
        readGauge(in, playerUseCase.mana(), MANA, MAX_MANA);
        playerUseCase.setCoins(in.getInt(COINS, playerUseCase.wallet().coins()));
        playerUseCase.hunger().restore(in.getInt(HUNGER, Hunger.SATISFIED));
        for (Ammo kind : Ammo.values()) {
            playerUseCase.pouch().add(kind, Math.max(0, in.getInt(keyOf(kind), 0)));
        }
        readInventory(in, playerUseCase);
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
    private void readPosition(SaveSection in, PlayerUseCase playerUseCase) {
        int tile = game.dimensions().tileSize();
        playerUseCase.moveTo(in.getInt(X, in.getInt(COL, playerUseCase.worldX() / tile) * tile),
                in.getInt(Y, in.getInt(ROW, playerUseCase.worldY() / tile) * tile));
        playerUseCase.face(directionOf(in.getString(DIRECTION, Direction.DOWN.name())));
        for (int step = 0; step < MAX_STEPS_BACK && insideSolidObject(playerUseCase); step++) {
            playerUseCase.moveBy(-playerUseCase.direction().dx() * tile, -playerUseCase.direction().dy() * tile);
        }
        // In the water, in a wall or outside the map: back to where a new game starts
        if (onSolidTile(playerUseCase)) {
            playerUseCase.setDefaultPositions();
        }
    }

    private boolean onSolidTile(PlayerUseCase playerUseCase) {
        Box box = playerUseCase.solidBoxInWorld();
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
    private boolean insideSolidObject(PlayerUseCase playerUseCase) {
        for (ItemUseCase itemUseCase : game.world().objectsHere()) {
            if (itemUseCase != null && itemUseCase.isSolid()
                    && itemUseCase.solidBoxInWorld().intersects(playerUseCase.solidBoxInWorld())) {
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
        int max = Math.min(StandardLevelingRulesUseCase.MAX_LIFE, in.getInt(MAX_LIFE, life.max()));
        life.resetTo(max);
        life.drain(max - Math.clamp(in.getInt(LIFE, max), 0, max));
    }

    private static void readGauge(SaveSection in, Gauge gauge, String current, String max) {
        gauge.resetTo(in.getInt(max, gauge.max()));
        gauge.drain(gauge.max() - Math.clamp(in.getInt(current, gauge.max()), 0, gauge.max()));
    }

    // What the save does not have stays as it is now
    private static CharacterProgress progressOf(SaveSection in, PlayerUseCase playerUseCase) {
        Experience now = playerUseCase.growth().progress().experience();
        CoreStats stats = playerUseCase.growth().progress().stats();
        Experience experience = new Experience(in.getInt(LEVEL, now.level()), in.getInt(EXP, now.exp()),
                in.getInt(NEXT_LEVEL_EXP, now.nextLevelExp()));
        CoreStats readStats = new CoreStats(
                Math.min(StandardLevelingRulesUseCase.MAX_LIFE, in.getInt(MAX_LIFE, playerUseCase.life().max())),
                in.getInt(STRENGTH, stats.strength()), in.getInt(DEXTERITY, stats.dexterity()));
        return new CharacterProgress(experience, readStats);
    }

    // Items by their stable id; what is held is saved as its place in the inventory
    private static void writeInventory(SaveSection out, PlayerUseCase playerUseCase) {
        List<SaveSection> items = new ArrayList<>();
        for (ItemUseCase itemUseCase : playerUseCase.inventory().items()) {
            SaveSection entry = new SaveSection().putString(ITEM_ID, itemUseCase.id().name()).putInt(AMOUNT,
                    itemUseCase.amount());
            ItemDetailsUseCase.write(entry, itemUseCase);
            items.add(entry);
        }
        EquipmentUseCase used = playerUseCase.equipment();
        out.putSections(INVENTORY, items).putInt(WEAPON_SLOT, slotOf(playerUseCase, used.weapon()))
                .putInt(SHIELD_SLOT, slotOf(playerUseCase, used.shield()))
                .putInt(VEST_SLOT, slotOf(playerUseCase, used.vest().orElse(null)))
                .putInt(BOOTS_SLOT, slotOf(playerUseCase, used.boots().orElse(null)));
        playerUseCase.equipment().vest().ifPresent(vest -> out.putInt(VEST_SHOTS, vest.shotsLeft()));
    }

    private static int slotOf(PlayerUseCase playerUseCase, ItemUseCase itemUseCase) {
        return itemUseCase == null ? NONE : playerUseCase.inventory().items().indexOf(itemUseCase);
    }

    // An older save without an inventory keeps the one of a new game
    private void readInventory(SaveSection in, PlayerUseCase playerUseCase) {
        List<SaveSection> saved = in.getSections(INVENTORY);
        if (saved.isEmpty() && !in.has(INVENTORY)) {
            playerUseCase.belongings().setItems();
            return;
        }
        playerUseCase.inventory().clear();
        // What is held is always in the bag: held nowhere, the hands were empty
        if (in.getInt(WEAPON_SLOT, 0) == NONE) {
            playerUseCase.belongings().disarm();
        }
        for (SaveSection entry : saved) {
            ItemIdsUseCase.parse(entry.getString(ITEM_ID, "")).ifPresent(id -> addIfRoom(playerUseCase, itemOf(entry,
                    id),
                    entry.getInt(AMOUNT, 1)));
        }
        for (String slot : List.of(WEAPON_SLOT, SHIELD_SLOT, VEST_SLOT, BOOTS_SLOT)) {
            carriedFrom(playerUseCase, saved, in.getInt(slot, NONE)).ifPresent(itemUseCase -> putOn(playerUseCase,
                    itemUseCase));
        }
        playerUseCase.equipment().vest().ifPresent(vest -> vest.setShotsLeft(in.getInt(VEST_SHOTS,
                BulletproofVestUseCase.SHOTS)));
    }

    private ItemUseCase itemOf(SaveSection entry, ItemId id) {
        ItemUseCase itemUseCase = catalog.create(id);
        ItemDetailsUseCase.read(entry, itemUseCase);
        return itemUseCase;
    }

    private static void addIfRoom(PlayerUseCase playerUseCase, ItemUseCase itemUseCase, int amount) {
        itemUseCase.setAmount(Math.clamp(amount, 1, ItemBagUseCase.MOST_IN_A_SLOT));
        if (ItemBagUseCase.hasRoomFor(playerUseCase.inventory(), itemUseCase)) {
            ItemBagUseCase.store(playerUseCase.inventory(), itemUseCase);
        }
    }

    // By its id, not by its place: in older saves alike items had a slot each, and now they share one
    private Optional<ItemUseCase> carriedFrom(PlayerUseCase playerUseCase, List<SaveSection> saved, int slot) {
        if (slot < 0 || slot >= saved.size()) {
            return Optional.empty();
        }
        SaveSection entry = saved.get(slot);
        return ItemIdsUseCase.parse(entry.getString(ITEM_ID, "")).map(id -> itemOf(entry, id)).flatMap(held
                -> playerUseCase.inventory().items()
                .stream().filter(held::isLike).findFirst());
    }

    private static void putOn(PlayerUseCase playerUseCase, ItemUseCase itemUseCase) {
        if (itemUseCase instanceof WeaponUseCase weaponUseCase) {
            playerUseCase.equip(weaponUseCase);
        } else if (itemUseCase instanceof ShieldUseCase shieldUseCase) {
            playerUseCase.equip(shieldUseCase);
        } else if (itemUseCase instanceof BulletproofVestUseCase vest) {
            playerUseCase.wear(vest);
        } else if (itemUseCase instanceof BootsUseCase bootsUseCase) {
            playerUseCase.equipment().wear(bootsUseCase);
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
