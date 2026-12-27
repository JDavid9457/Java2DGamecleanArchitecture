package domain.model.game;

/**
 * Stable name of each kind of item, used to save and load games.
 *
 * The name of each constant is written in the save files: <b>never rename
 * or remove one</b>, or old saves will not load. To add an item, add a
 * constant at the end and register it in the ItemCatalog.
 */
public enum ItemId {
    AXE,
    BLUE_POTION,
    BLUE_SHIELD,
    BOOTS,
    BRONZE_COIN,
    CHEST,
    DOOR,
    HEART,
    KEY,
    MANA_CRYSTAL,
    NORMAL_SWORD,
    RED_POTION,
    SAVE_POINT,
    WOOD_SHIELD,
    PICKAXE,
    CHAINSAW,
    EMPTY_BOTTLE,
    BOTTLE_PACK,
    PISTOL,
    MACHINE_GUN,
    AMMO_BOX,
    BANKNOTE,
    CASH_BUNDLE,
    FLASHLIGHT,
    MEDKIT,
    MONEY_CARD,
    PHONE,
    LASER_GUN,
    BATTERY,
    VEST,
    GRENADES,
    MOLOTOVS,
    LAPTOP,
    MAGIC_BOOK,
    SHOTGUN,
    SHELLS,
    HOLLOW_ROUNDS,
    FIRE_ROUNDS,
    BLAST_ROUNDS,
    SHOCK_ROUNDS,
    WEAPON_KIT,
    LIQUOR,
    CIGARETTE,
    MUSHROOM,
    CAR_WHEEL,
    CAR_ENGINE,
    FUEL_CAN,
    GOLD_NUGGET,
    SILVER_ORE,
    RUBY,
    MEAT,
    EGG,
    PELT
}
