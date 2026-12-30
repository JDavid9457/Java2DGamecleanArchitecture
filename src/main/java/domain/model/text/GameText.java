package domain.model.text;

import java.util.List;
import java.util.Locale;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import domain.model.character.BodyPart;
import domain.model.exceptions.BusinessErrorMessage;
import domain.model.game.Ammo;
import domain.model.game.GameMap;
import domain.model.game.Meal;
import domain.model.game.Ore;
import domain.model.hack.HackOrder;
import domain.model.hack.HackTechnique;
import domain.model.item.WeaponStat;
import domain.model.text.gateway.PhraseRepository;
import domain.model.text.gateway.WordingRepository;
import domain.model.time.MealTime;
import domain.model.time.TimeOfDay;
import domain.model.vehicle.CarPart;
import domain.model.vehicle.TruckState;

/**
 * Every text the player can read, except those of the story. Here are only
 * their names: the words are in one file for each language, "res/text/en.properties"
 * and "res/text/es.properties". Texts with %s / %d are format patterns: use
 * {@link WordingRepository#formatted(Object...)}.
 */
public enum GameText implements WordingRepository {

    // ------------------------------------------------------------------
    // Window and title screen
    // ------------------------------------------------------------------
    WINDOW_TITLE,
    GAME_TITLE,
    NEW_GAME,
    LOAD_GAME,
    TITLE_OPTIONS,
    TITLE_QUIT,
    BACK,

    // ------------------------------------------------------------------
    // Pause, game over
    // ------------------------------------------------------------------
    PAUSED,
    GAME_OVER,
    RETRY,
    QUIT,

    // ------------------------------------------------------------------
    // Options
    // ------------------------------------------------------------------
    OPTIONS,
    GRAPHICS,
    FULL_SCREEN,
    WINDOW_SIZE,
    /** Window size between arrows: LEFT / RIGHT change it. */
    WINDOW_SIZE_VALUE,
    WINDOW_SIZE_IN_FULL_SCREEN,
    SOUND,
    MUSIC,
    SOUND_EFFECTS,
    /** %d volume in percent, next to the volume bar. */
    VOLUME_PERCENT,
    /** Shown instead of the percent when a volume is at 0. */
    VOLUME_OFF,
    CONTROL,
    LANGUAGE,
    /** The language between arrows: LEFT / RIGHT change it. */
    LANGUAGE_VALUE,
    END_GAME,
    END_GAME_QUESTION,
    YES,
    NO,

    /** Rows of the Control page: {action, key}. */
    CONTROLS,

    // ------------------------------------------------------------------
    // Character screen
    // ------------------------------------------------------------------
    LEVEL,
    LIFE,
    MANA,
    STRENGTH,
    DEXTERITY,
    ATTACK,
    DEFENSE,
    EXP,
    NEXT_LEVEL,
    COIN,
    WEAPON,
    SHIELD,
    /** %d current, %d maximum (life and mana). */
    CURRENT_OF_MAX,

    // ------------------------------------------------------------------
    // Trade
    // ------------------------------------------------------------------
    BUY,
    SELL,
    LEAVE,
    ESC_BACK,
    /** %d coins. */
    YOUR_COIN,
    COME_AGAIN,

    // ------------------------------------------------------------------
    // Messages while playing
    // ------------------------------------------------------------------
    /** %s item name. */
    GOT_ITEM,
    NOT_ENOUGH_COINS,
    INVENTORY_FULL,
    ITEM_EQUIPPED,
    CANNOT_USE,
    SAVE_FROM_NEWER_VERSION,
    NOTHING_TO_SELL,
    /** %s what the player has left on the floor. */
    ITEM_LEFT,
    NO_ROOM_ON_THE_FLOOR,
    INVENTORY_HELP,
    /** %s the gun, %d its bullets. */
    SPARE_AMMO,
    /** %d damage. */
    DAMAGE_DEALT,
    /** %s monster name. */
    KILLED,
    PARRY,
    /** %d experience points. */
    EXP_GAINED,
    /** %d new level. */
    LEVEL_UP,
    /** %d amount. */
    MONEY_GAINED,
    /** %d amount. */
    LIFE_GAINED,
    /** %d amount. */
    MANA_GAINED,
    /** %s the potion, %d mana. */
    HASTE_DRUNK,
    LIFE_ALREADY_FULL,
    POTION_DRUNK,
    FELL_INTO_PIT,
    HEALING_POOL,

    // ------------------------------------------------------------------
    // Characters
    // ------------------------------------------------------------------
    OLD_MAN,
    OLD_MAN_DIALOGUES,
    BOOK_ASKED,
    BOOK_REMINDER,
    /** %d the money. */
    BOOK_THANKS,
    ELENA,
    ELENA_DIALOGUES,
    NICO,
    NICO_DIALOGUES,
    RAMON,
    RAMON_DIALOGUES,
    ANA,
    ANA_DIALOGUES,
    BRUNO,
    BRUNO_DIALOGUES,
    EFRAIN,
    EFRAIN_DIALOGUES,
    SAMUEL,
    SAMUEL_DIALOGUES,
    LUCIA,
    LUCIA_DIALOGUES,
    SARA,
    SARA_DIALOGUES,
    IRENE,
    IRENE_DIALOGUES,
    TOMAS,
    TOMAS_DIALOGUES,
    /** The artificial intelligence of the laboratory. */
    VEGA,
    VEGA_SCREEN,
    LAPTOP,
    MAGIC_BOOK,
    MAGIC_BOOK_DESCRIPTION,
    MERCHANT_GREETING,
    GREEN_SLIME,
    ZOMBIE,
    ROBOT,
    ROBOT_WAR,
    ROBOT_FACTORY,
    ROBOT_SAPPER,
    ROBOT_MISSILE,
    ROBOT_ROCKET,
    MISSILE,
    ROBOT_DRONE,
    ROBOT_MEDIC,
    BANDIT,
    SOLDIER,
    SWIMMING,
    RAIN_STARTS,
    RAIN_STOPS,
    HACK_NO_PHONE,
    /** The key that takes out the phone, shown over a robot in reach. */
    HACK_KEY,
    HACK_LOCKED,
    HACK_ON_GUARD,
    HACK_NOTHING_NEAR,
    ALLY_DESTROYED,
    HACK_LOST,
    HACK_FAILED,
    HACK_DONE,
    HACK_NO_PLACE,
    REPAIR_NOT_NEEDED,
    REPAIR_TOO_FAR,
    /** %d charges. */
    REPAIR_NO_CHARGES,
    HACK_MENU_TITLE,
    HACK_MENU,
    HACK_TITLE,
    HACK_HELP,
    /** %d: how many mistakes are still forgiven. */
    HACK_TRIES,
    TERMINAL_TITLE,
    TERMINAL_HELP,
    TERMINAL_ADDRESS,
    TERMINAL_TRIED,
    /** Letters in their place, of all the letters. */
    TERMINAL_MATCH,
    TERMINAL_REMOVED,
    /** Five letters each, like one another, so each wrong one tells something. */
    PASSWORDS,
    HACK_CHOOSE,
    HACK_PLACE_HELP,
    HACK_ORDER_PROTECT,
    HACK_ORDER_ATTACK,
    HACK_ORDER_GO_TO,
    HACK_ORDER_EXPLORE,
    HACK_ORDER_REPAIR,
    HACK_ORDER_WORK,
    HACK_ORDER_SHUT_DOWN,
    HACK_ORDER_BLOW_UP,
    ZOMBIE_GETS_UP,
    ZOMBIE_LOST_HEAD,
    ZOMBIE_LOST_ARM,
    ZOMBIE_LOST_LEGS,
    MONEY_STOLEN,

    // ------------------------------------------------------------------
    // Items: name and description
    // ------------------------------------------------------------------
    AXE,
    AXE_DESCRIPTION,
    PICKAXE,
    PICKAXE_DESCRIPTION,
    CHAINSAW,
    CHAINSAW_DESCRIPTION,
    CHAINSAW_OVERHEATED,
    CHAINSAW_HOT,
    STONE,
    BULLET,
    PISTOL,
    PISTOL_DESCRIPTION,
    MACHINE_GUN,
    MACHINE_GUN_DESCRIPTION,
    LASER_GUN,
    LASER_GUN_DESCRIPTION,
    BATTERY,
    BATTERY_DESCRIPTION,
    CHARGES_GAINED,
    DEER,
    DEER_NOISE,
    CHICKEN,
    CHICKEN_NOISE,
    DOG,
    DOG_NOISE,
    CAT,
    CAT_NOISE,
    COW,
    COW_NOISE,
    SHEEP,
    SHEEP_NOISE,
    WOLF,
    WOLF_NOISE,
    /** %d the life it gives back. */
    FOOD_DESCRIPTION,
    /** %s what it is, %d the life it gave back. */
    FOOD_EATEN,
    NOT_HUNGRY,
    /** %d the life it gives back, %d the magic. */
    DRINK_DESCRIPTION,
    TIME_FOR_BREAKFAST,
    TIME_FOR_LUNCH,
    TIME_FOR_DINNER,
    STARVING,
    HUNGRY_LINES,
    PELT,
    PELT_DESCRIPTION,
    MAP_MINE,
    MAP_LABORATORY,
    MAP_LEAK_LAB,
    MAP_RESTAURANT,
    MAP_HOSPITAL,
    MAP_ARMORY,
    REGION_TOWN,
    REGION_HOSPITAL,
    REGION_VILLAGE,
    REGION_CLEARING,
    REGION_RUINS,
    REGION_BASE,
    REGION_DESERT,
    REGION_SLIME_WOODS,
    REGION_QUARRY,
    REGION_FACTORY,
    REGION_FARMLAND,
    REGION_SWAMP,
    REGION_LAKE,
    REGION_SOUTH_CLEARING,
    REGION_NORTH_WOODS,
    ORE_DESCRIPTION,
    ROBOT_MINES,
    ROBOT_MINED,
    /** %s what it brings. */
    ROBOT_GIVES,
    TRUCK,
    PART_DESCRIPTION,
    TRUCK_NEEDS,
    TRUCK_HINT,
    REPAIRING,
    REPAIRING_TOGETHER,
    PART_FITTED,
    TRUCK_FIXED,
    DRIVING_HELP,
    NO_ROOM_TO_GET_OUT,
    ROBOT_FETCHES,
    ROBOT_FOUND,
    ROBOT_FETCHED,
    LIQUOR,
    LIQUOR_DESCRIPTION,
    CIGARETTE,
    CIGARETTE_DESCRIPTION,
    MUSHROOM,
    MUSHROOM_DESCRIPTION,
    THREW_UP,
    BOTTLE_DESCRIPTION,
    /** What a merchant who also improves weapons does. */
    IMPROVE,
    ARMORY_TITLE,
    YOUR_MONEY,
    IT_COSTS,
    /** The benches where things are made. */
    CRAFT_GADGETS,
    CRAFT_GADGETS_HELLO,
    CRAFT_ROBOTS,
    CRAFT_ROBOTS_HELLO,
    CRAFT_NEEDS,
    CRAFT_MISSING,
    /** %s what. */
    CRAFT_DONE,
    CRAFT_REPAIR,
    CRAFT_REPAIR_DESCRIPTION,
    CRAFT_NO_DAMAGED_ROBOT,
    /** %d how many. */
    CRAFT_ROBOTS_MENDED,
    CRAFT_HELP,
    /** One shot of the laser gun. */
    CHARGE,
    SHOTGUN,
    SHOTGUN_DESCRIPTION,
    SHELLS,
    SHELLS_DESCRIPTION,
    HOLLOW_ROUNDS,
    HOLLOW_ROUNDS_DESCRIPTION,
    FIRE_ROUNDS,
    FIRE_ROUNDS_DESCRIPTION,
    BLAST_ROUNDS,
    BLAST_ROUNDS_DESCRIPTION,
    SHOCK_ROUNDS,
    SHOCK_ROUNDS_DESCRIPTION,
    ROUNDS_GAINED,
    COMMON_ROUNDS,
    ROUNDS_LOADED,
    NO_ROUNDS_FOR_IT,
    WEAPON_KIT,
    SILENCER,
    SILENCER_DESCRIPTION,
    /** The screen where weapons are improved. */
    WORKSHOP_TITLE,
    STAT_DAMAGE,
    STAT_POWER,
    STAT_RATE,
    STAT_RANGE,
    /** %s how many hits or shots a second. */
    A_SECOND,
    /** %s how far, one tile a metre. */
    IN_TILES,
    ROUNDS_ROW,
    SILENCER_WORN,
    SILENCER_NOT_WORN,
    AT_ITS_BEST,
    /** %s the number, %d its level. */
    STAT_IMPROVED,
    STAT_AT_ITS_BEST,
    KIT_NEEDED,
    SILENCER_NEEDED,
    SILENCER_ON,
    SILENCER_OFF,
    COMMON_ROUNDS_LOADED,
    NO_WEAPON_TO_IMPROVE,
    WORKSHOP_HELP,
    WEAPON_KIT_DESCRIPTION,
    VERA,
    VERA_GREETING,
    COOK,
    COOK_GREETING,
    AMMO_BOX,
    AMMO_BOX_DESCRIPTION,
    BULLETS_GAINED,
    BOTTLE,
    BOTTLES_GAINED,
    BOTTLE_GAINED,
    BOTTLE_PACK,
    GRENADE,
    GRENADES,
    GRENADES_DESCRIPTION,
    GRENADES_GAINED,
    MOLOTOV,
    MOLOTOVS,
    MOLOTOVS_DESCRIPTION,
    MOLOTOVS_GAINED,
    FLAMES,
    BOTTLE_PACK_DESCRIPTION,
    STONES_GAINED,
    BLUE_SHIELD,
    BLUE_SHIELD_DESCRIPTION,
    WOOD_SHIELD,
    WOOD_SHIELD_DESCRIPTION,
    NORMAL_SWORD,
    NORMAL_SWORD_DESCRIPTION,
    KEY,
    KEY_DESCRIPTION,
    RED_POTION,
    /** %d hearts it fills. */
    RED_POTION_DESCRIPTION,
    BLUE_POTION,
    /** %d seconds the speed lasts. */
    BLUE_POTION_DESCRIPTION,
    BOOTS,
    BOOTS_DESCRIPTION,
    BOOTS_ON,
    BOOTS_OFF,
    VEST,
    /** %d shots it stops. */
    VEST_DESCRIPTION,
    VEST_TORN,
    VEST_REPLACED,
    PHONE,
    PHONE_DESCRIPTION,
    FLASHLIGHT,
    FLASHLIGHT_DESCRIPTION,
    MEDKIT,
    MONEY_CARD,
    MEDKIT_DESCRIPTION,
    LIFE_FILLED,
    MEDKIT_USED,
    LIFE_ALREADY_FULL_MEDKIT,
    CHEST,
    DOOR,
    SAVE_POINT,
    /** %d: the slot number. */
    SAVE_QUESTION,
    /** %d: the slot number. */
    OVERWRITE_QUESTION,
    GAME_SAVED,
    LOAD_TITLE,
    SAVE_TITLE,
    /** %d: the slot number. */
    SLOT_NAME,
    SLOT_EMPTY,
    SLOT_DAMAGED,
    /** Time played, level and map. */
    SLOT_DETAILS,
    MAP_WORLD,
    MAP_INTERIOR,
    SAVE_FAILED,
    BRONZE_COIN,
    BANKNOTE,
    CASH_BUNDLE,
    HEART,
    MANA_CRYSTAL,
    FIREBALL,
    ROCK,
    LASER,

    // ------------------------------------------------------------------
    // Lines said out loud, in a bubble over the head
    // ------------------------------------------------------------------

    SOLDIER_LINES,
    ZOMBIE_LINES,
    ROBOT_LINES,
    WAR_ROBOT_LINES,
    WAR_ROBOT_AIMS,
    FACTORY_ROBOT_LINES,
    FACTORY_ROBOT_CHARGES,
    SAPPER_LINES,
    MISSILE_ROBOT_LINES,
    MISSILE_ROBOT_AIMS,
    DRONE_LINES,
    DRONE_CALLS,
    MEDIC_LINES,
    MEDIC_HEALS,
    BANDIT_LINES,
    STUNNED_LINES,
    DIZZY_LINES,
    BANDIT_STOLE,
    ROBOT_SELF_DESTRUCT,
    EXPLOSION,
    ROBOT_CONNECTED,
    ROBOT_INTRUDER,
    ROBOT_SHUTS_DOWN,
    ROBOT_OVERLOAD,
    ROBOT_BOMB,
    ROBOT_PROTECTS,
    ROBOT_ATTACKS,
    ROBOT_EXPLORES,
    ROBOT_EXPLORED,
    ROBOT_TIRED,
    ROBOT_GOES,
    ROBOT_REPAIRING,
    ROBOT_REPAIRED,
    ROBOT_ALLY,
    ROBOT_NOT_DIZZY,
    NO_BULLETS_LINES,
    DRUNK_LINES,
    SICK_LINES,
    SMOKING_LINES,
    VISION_LINES,
    NO_SHELLS_LINES,
    NO_CHARGE_LINES,
    LAST_ONE_LINES,

    // ------------------------------------------------------------------
    // Errors shown to the player
    // ------------------------------------------------------------------
    ERROR_TITLE,
    /** %s the error. */
    CRASH_MESSAGE,

    // Food, minerals and parts of the truck
    MEAL_MEAT,
    MEAL_EGG,
    MEAL_AREPA,
    MEAL_EMPANADA,
    MEAL_STEW,
    MEAL_JUICE,
    ORE_GOLD,
    ORE_SILVER,
    ORE_RUBY,
    PART_WHEEL,
    PART_ENGINE,
    PART_FUEL,

    // ------------------------------------------------------------------
    // Explored map screen
    // ------------------------------------------------------------------
    /** %d percent of the current map explored. */
    MAP_EXPLORED,
    MAP_CLOSE_HINT,
    MAP_LEGEND_YOU,
    MAP_LEGEND_GOAL,
    MAP_LEGEND_ALLY,
    MAP_LEGEND_ENEMY,
    MAP_LEGEND_PEOPLE,
    MAP_LEGEND_ANIMAL,
    MAP_LEGEND_ITEM,
    MAP_LEGEND_COMPUTER,
    MAP_GOAL_TITLE,
    MAP_NO_GOAL,
    MAP_PERIOD_DAWN,
    MAP_PERIOD_DAY,
    MAP_PERIOD_DUSK,
    MAP_PERIOD_NIGHT,
    MAP_WEATHER_CLEAR,
    MAP_WEATHER_RAIN,
    MAP_WIND_CALM,
    MAP_WIND_BREEZE,
    MAP_WIND_STRONG,

    // ------------------------------------------------------------------
    // Additional hacking techniques
    // ------------------------------------------------------------------
    HACK_TECH_PASSWORD,
    HACK_TECH_SIGNAL,
    HACK_TECH_PULSE,
    HACK_TECH_COMMANDS,
    HACK_TECH_CIRCUITS,
    HACK_TECH_EXPLOIT,
    /** %s selected technique name shown between arrows. */
    HACK_MENU_TECHNIQUE,
    /** %s the easiest way into that robot. */
    HACK_WEAK_SPOT,
    /** %d locked, %d in all. */
    HACK_PULSE_LOCKED,
    /** %d how alike they are, in percent. */
    HACK_PULSE_MATCH,
    /** %d made, %d the last one. */
    HACK_PULSE_MISTAKES,
    HACK_PULSE_TARGET,
    HACK_PULSE_YOURS,
    /** Both signals are alike: it can be locked. */
    HACK_PULSE_CAUGHT,
    HACK_PULSE_FREQUENCY,
    HACK_PULSE_AMPLITUDE,
    HACK_PULSE_LOCK,
    HACK_PULSE_HELP,
    HACK_COMMANDS_TITLE,
    HACK_COMMANDS_HELP,
    HACK_CIRCUITS_TITLE,
    HACK_CIRCUITS_HELP,
    /** %d rotations remaining. */
    HACK_CIRCUITS_MOVES,
    /** Where the power comes in, and where it has to get to. */
    HACK_CIRCUITS_IN,
    HACK_CIRCUITS_CORE,
    HACK_EXPLOIT_TITLE,
    HACK_EXPLOIT_HELP,
    /** %d found, %d required. */
    HACK_EXPLOIT_NODES;

    /**
     * @param lines  what may be said, not empty
     * @param random picks one, not null
     * @return one of the lines, at random
     */
    public static String pick(List<String> lines, RandomGenerator random) {
        return lines.get(random.nextInt(lines.size()));
    }

    /** @return the inventory description: the name in brackets, then the text on the next line */
    public static PhraseRepository itemDescription(PhraseRepository name, PhraseRepository text) {
        return () -> "[" + name.text() + "]\n" + text.text();
    }

    /**
     * @param time the hour at which a meal begins, not null
     * @return what says that it is time to eat
     */
    public static GameText mealTime(TimeOfDay time) {
        return switch (MealTime.beginningAt(time).orElse(MealTime.LUNCH)) {
            case BREAKFAST -> TIME_FOR_BREAKFAST;
            case LUNCH -> TIME_FOR_LUNCH;
            case DINNER -> TIME_FOR_DINNER;
        };
    }

    /** @return the name of the map with that index, as the list of saved games shows it */
    public static String mapName(int map) {
        if (map == GameMap.GOLD_MINE.ordinal()) {
            return MAP_MINE.text();
        }
        if (map == GameMap.LABORATORY.ordinal()) {
            return MAP_LABORATORY.text();
        }
        if (map == GameMap.LEAK_LAB.ordinal()) {
            return MAP_LEAK_LAB.text();
        }
        if (map == GameMap.RESTAURANT.ordinal()) {
            return MAP_RESTAURANT.text();
        }
        if (map == GameMap.HOSPITAL.ordinal()) {
            return MAP_HOSPITAL.text();
        }
        if (map == GameMap.ARMORY.ordinal()) {
            return MAP_ARMORY.text();
        }
        return (map == GameMap.WORLD.ordinal() ? MAP_WORLD : MAP_INTERIOR).text();
    }

    /**
     * @param round the bullets just chosen, not null
     * @return the message that says so
     */
    public static String roundsLoaded(Ammo round) {
        return ROUNDS_LOADED.formatted(roundsName(round));
    }

    /**
     * @param stat a number of a weapon, not null
     * @return what it is called
     */
    public static GameText statName(WeaponStat stat) {
        return switch (stat) {
            case DAMAGE -> STAT_DAMAGE;
            case POWER -> STAT_POWER;
            case RATE -> STAT_RATE;
            case RANGE -> STAT_RANGE;
        };
    }

    /**
     * @param supply something carried in the pouch, not null
     * @return what one of them is called
     */
    public static GameText supplyName(Ammo supply) {
        return switch (supply) {
            case STONE -> STONE;
            case BOTTLE -> BOTTLE;
            case BULLET -> BULLET;
            case BATTERY -> CHARGE;
            case GRENADE -> GRENADE;
            case MOLOTOV -> MOLOTOV;
            default -> roundsName(supply);
        };
    }

    /**
     * @param round what a gun fires, not null
     * @return its name, without a sentence around it
     */
    public static GameText roundsName(Ammo round) {
        return switch (round) {
            case SHELL -> SHELLS;
            case HOLLOW_POINT -> HOLLOW_ROUNDS;
            case INCENDIARY -> FIRE_ROUNDS;
            case EXPLOSIVE -> BLAST_ROUNDS;
            case SHOCK -> SHOCK_ROUNDS;
            default -> COMMON_ROUNDS;
        };
    }

    /**
     * @param error the rule the player ran into, not null
     * @return how it is told to them
     */
    public static GameText problem(BusinessErrorMessage error) {
        return switch (error) {
            case NOT_ENOUGH_COINS -> NOT_ENOUGH_COINS;
            case INVENTORY_FULL -> INVENTORY_FULL;
            case ITEM_EQUIPPED -> ITEM_EQUIPPED;
            case CANNOT_USE -> CANNOT_USE;
            case SAVE_FROM_NEWER_VERSION -> SAVE_FROM_NEWER_VERSION;
            case NOTHING_TO_SELL -> NOTHING_TO_SELL;
        };
    }

    /** @return what something to eat is called, never null */
    public static GameText mealName(Meal meal) {
        return switch (meal) {
            case MEAT -> MEAL_MEAT;
            case EGG -> MEAL_EGG;
            case AREPA -> MEAL_AREPA;
            case EMPANADA -> MEAL_EMPANADA;
            case STEW -> MEAL_STEW;
            case JUICE -> MEAL_JUICE;
        };
    }

    /** @return what a mineral is called, never null */
    public static GameText oreName(Ore ore) {
        return switch (ore) {
            case GOLD -> ORE_GOLD;
            case SILVER -> ORE_SILVER;
            case RUBY -> ORE_RUBY;
        };
    }

    /** @return what a part of the truck is called, never null */
    public static GameText partName(CarPart part) {
        return switch (part) {
            case WHEEL -> PART_WHEEL;
            case ENGINE -> PART_ENGINE;
            case FUEL -> PART_FUEL;
        };
    }

    /**
     * @param truck how it is, not null
     * @return what it still needs
     */
    public static String truckNeeds(TruckState truck) {
        String parts = Stream.of(CarPart.values()).filter(part -> truck.missing(part) > 0)
                .map(part -> truck.missing(part) + " x " + partName(part).text().toLowerCase(Locale.ROOT))
                .collect(Collectors.joining(", "));
        return TRUCK_NEEDS.formatted(parts, TRUCK_HINT);
    }

    /**
     * @param technique hacking method, not null
     * @return localized name shown in the phone menu
     */
    public static GameText techniqueName(HackTechnique technique) {
        return switch (technique) {
            case PASSWORD -> HACK_TECH_PASSWORD;
            case SIGNAL -> HACK_TECH_SIGNAL;
            case PULSE -> HACK_TECH_PULSE;
            case COMMANDS -> HACK_TECH_COMMANDS;
            case CIRCUITS -> HACK_TECH_CIRCUITS;
            case EXPLOIT -> HACK_TECH_EXPLOIT;
        };
    }

    /**
     * @param order what a hacked robot can be told, not null
     * @return how the phone lists it
     */
    public static GameText orderName(HackOrder order) {
        return switch (order) {
            case PROTECT -> HACK_ORDER_PROTECT;
            case ATTACK -> HACK_ORDER_ATTACK;
            case GO_TO -> HACK_ORDER_GO_TO;
            case EXPLORE -> HACK_ORDER_EXPLORE;
            case REPAIR -> HACK_ORDER_REPAIR;
            case WORK -> HACK_ORDER_WORK;
            case SHUT_DOWN -> HACK_ORDER_SHUT_DOWN;
            case BLOW_UP -> HACK_ORDER_BLOW_UP;
        };
    }

    /**
     * @param part what a zombie has just lost, not null
     * @return the message that says so
     */
    public static GameText zombieLost(BodyPart part) {
        return switch (part) {
            case HEAD -> ZOMBIE_LOST_HEAD;
            case LEFT_ARM, RIGHT_ARM -> ZOMBIE_LOST_ARM;
            case LEGS -> ZOMBIE_LOST_LEGS;
        };
    }
}
