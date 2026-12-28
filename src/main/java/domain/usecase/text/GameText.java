package domain.usecase.text;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import domain.model.character.BodyPart;
import domain.model.game.Ammo;
import domain.model.game.GameMap;
import domain.model.game.Meal;
import domain.model.game.Ore;
import domain.model.hack.HackOrder;
import domain.model.vehicle.CarPart;
import domain.model.vehicle.TruckState;

/**
 * Every text the player can read, in one place, so it can be reviewed or
 * translated without touching the game logic. Texts with %s / %d are
 * format patterns: use {@code String.formatted(...)}.
 */
public final class GameText {

    private GameText() {
    }

    // ------------------------------------------------------------------
    // Window and title screen
    // ------------------------------------------------------------------
    public static final String WINDOW_TITLE = "2D Adventure";
    public static final String GAME_TITLE = "Blue Boy Adventure";
    public static final String NEW_GAME = "NEW GAME";
    public static final String LOAD_GAME = "LOAD GAME";
    public static final String TITLE_OPTIONS = "OPTIONS";
    public static final String TITLE_QUIT = "QUIT";
    public static final String BACK = "Back";

    // ------------------------------------------------------------------
    // Pause, game over
    // ------------------------------------------------------------------
    public static final String PAUSED = "PAUSED";
    public static final String GAME_OVER = "Game Over";
    public static final String RETRY = "Retry";
    public static final String QUIT = "Quit";

    // ------------------------------------------------------------------
    // Options
    // ------------------------------------------------------------------
    public static final String OPTIONS = "Options";
    public static final String GRAPHICS = "Graphics";
    public static final String FULL_SCREEN = "Full Screen";
    public static final String WINDOW_SIZE = "Window Size";
    /** Window size between arrows: LEFT / RIGHT change it. */
    public static final String WINDOW_SIZE_VALUE = "<  %s  >";
    public static final String WINDOW_SIZE_IN_FULL_SCREEN = "(used when not \nin full screen)";
    public static final String SOUND = "Sound";
    public static final String MUSIC = "Music";
    public static final String SOUND_EFFECTS = "Effects";
    /** %d volume in percent, next to the volume bar. */
    public static final String VOLUME_PERCENT = "%d%%";
    /** Shown instead of the percent when a volume is at 0. */
    public static final String VOLUME_OFF = "Off";
    public static final String CONTROL = "Control";
    public static final String END_GAME = "End Game";
    public static final String END_GAME_QUESTION = "Quit the game and \nreturn to the title screen?";
    public static final String YES = "Yes";
    public static final String NO = "No";

    /** Rows of the Control page: {action, key}. */
    public static final List<List<String>> CONTROLS = List.of(
            List.of("Move", "WASD"),
            List.of("Confirm/Attack", "ENTER"),
            List.of("Shoot/Cast", "F"),
            List.of("Guard (hold)", "SPACE"),
            List.of("Stone / Bottle", "G / B"),
            List.of("Grenade / Molotov", "E / Q"),
            List.of("Change Bullets", "X"),
            List.of("Phone", "H"),
            List.of("Character Screen", "C"),
            List.of("Pause", "P"),
            List.of("Options", "ESC"));

    // ------------------------------------------------------------------
    // Character screen
    // ------------------------------------------------------------------
    public static final String LEVEL = "Level";
    public static final String LIFE = "Life";
    public static final String MANA = "Mana";
    public static final String STRENGTH = "Strength";
    public static final String DEXTERITY = "Dexterity";
    public static final String ATTACK = "Attack";
    public static final String DEFENSE = "Defense";
    public static final String EXP = "Exp";
    public static final String NEXT_LEVEL = "Next Level";
    public static final String COIN = "Coin";
    public static final String WEAPON = "Weapon";
    public static final String SHIELD = "Shield";
    /** %d current, %d maximum (life and mana). */
    public static final String CURRENT_OF_MAX = "%d/%d";

    // ------------------------------------------------------------------
    // Trade
    // ------------------------------------------------------------------
    public static final String BUY = "Buy";
    public static final String SELL = "Sell";
    public static final String LEAVE = "Leave";
    public static final String ESC_BACK = "[ESC] Back";
    /** %d coins. */
    public static final String YOUR_COIN = "Your Money: $%d";
    public static final String COME_AGAIN = "Come again, hehe!";

    // ------------------------------------------------------------------
    // Messages while playing
    // ------------------------------------------------------------------
    /** %s item name. */
    public static final String GOT_ITEM = "You got a %s!";
    /** %d damage. */
    public static final String DAMAGE_DEALT = "%d damage!";
    /** %s monster name. */
    public static final String KILLED = "Killed the %s!";
    public static final String PARRY = "Parry!";
    /** %d experience points. */
    public static final String EXP_GAINED = "Exp + %d";
    /** %d new level. */
    public static final String LEVEL_UP = "You are level %d now!\nYou feel stronger!";
    /** %d amount. */
    public static final String MONEY_GAINED = "+$%d";
    /** %d amount. */
    public static final String LIFE_GAINED = "Life +%d";
    /** %d amount. */
    public static final String MANA_GAINED = "Mana +%d";
    /** %s potion name, %d life recovered. */
    /** %s the potion, %d mana. */
    public static final String HASTE_DRUNK = "You drink the %s!\nYou run twice as fast for %d seconds.\nYou keep the empty bottle.";
    public static final String LIFE_ALREADY_FULL = "Your health is fine!\nKeep the potion for later.";
    public static final String POTION_DRUNK = "You drink the %s!\nYour life has been recovered by %d.\nYou keep the empty bottle.";
    public static final String FELL_INTO_PIT = "You fall into a pit!";
    public static final String HEALING_POOL = "You drink the water. \nYour life and mana have been recovered.";

    // ------------------------------------------------------------------
    // Characters
    // ------------------------------------------------------------------
    public static final String OLD_MAN = "Old man";
    public static final List<String> OLD_MAN_DIALOGUES = List.of(
            "Hello, lad.",
            "So, you've come to this island to find \nthe treasure?",
            "I used to be a great wizard but now... \nI'm a bit too old for taking an adventure.",
            "Well, good luck on you!");
    public static final String BOOK_ASKED = "Hello, lad. I used to be a great wizard, \nbut I lost my book of spells in the ruins, \nto the northwest. The dead walk there... \nBring it to me and I will pay you well!";
    public static final String BOOK_REMINDER = "My book is still in the ruins, among the \npillars, far to the northwest. \nThe light of a flashlight scares the dead.";
    /** %d the money. */
    public static final String BOOK_THANKS = "My book of spells! I feel young again. \nHere, my savings: $%d. \nNow I can go with you, lad.";
    public static final String ELENA = "Elena";
    public static final List<String> ELENA_DIALOGUES = List.of(
            "Welcome! Do you like my flowers?",
            "When it gets dark we all go home. \nThe dead rise at night... stay inside!",
            "The merchant lives alone, to the west. \nHe has a bit of everything.");
    public static final String NICO = "Nico";
    public static final List<String> NICO_DIALOGUES = List.of(
            "I want a robot when I grow up!",
            "Get behind a robot with a phone, press H \nand it will be your friend. I saw it!",
            "A friendly robot can explore for you. \nIt draws the whole map by itself!");
    public static final String RAMON = "Ramon";
    public static final List<String> RAMON_DIALOGUES = List.of(
            "I was a soldier once. Not any more.",
            "There is a gold mine in the hill, north \nof the houses. Take a pickaxe... \nand a light. It is dark in there.",
            "Soldiers fire as soon as they see you. \nWith silent boots you get much closer.",
            "A grenade in the middle of a patrol... \nand then you run. Trust me.",
            "A bandit took your money? Run after him! \nHe drops it when he falls.");
    public static final String ANA = "Ana";
    public static final List<String> ANA_DIALOGUES = List.of(
            "Make yourself at home. \nYou can save your game in that computer.",
            "Have you seen Elena and Nico? \nThey are always out in the street.",
            "The old man next door has been so sad \nsince he lost his book.");
    public static final String BRUNO = "Bruno";
    public static final List<String> BRUNO_DIALOGUES = List.of(
            "Everything can be mended. Almost.",
            "One day I will build something big here. \nSomething with an engine!");
    public static final String SAMUEL = "Samuel";
    public static final List<String> SAMUEL_DIALOGUES = List.of(
            "Welcome to the town! You are safe here. \nNo zombie comes near these railings.",
            "No robots either, not even friendly ones. \nYours will wait for you out there.",
            "The white building is the laboratory. \nIrene lets everybody in, just be careful.");
    public static final String LUCIA = "Lucia";
    public static final List<String> LUCIA_DIALOGUES = List.of(
            "The cows give milk, the sheep give wool \nand the hens... give me headaches.",
            "Go on, pet them. They do not bite.",
            "At night the dead groan far away. \nThe animals do not even wake up.");
    public static final String SARA = "Sara";
    public static final List<String> SARA_DIALOGUES = List.of(
            "The dog is mine! Well, he is everybody's.",
            "There is a giant face in the laboratory. \nIts eyes are closed. Is it dreaming?",
            "Mum says I can go out of the town \nwhen I am older. Much older.");
    public static final String IRENE = "Irene";
    public static final List<String> IRENE_DIALOGUES = List.of(
            "Welcome to the laboratory. Look at \neverything, but do not drink anything.",
            "VEGA is in the server room. We built it \nto look after all the robots of the island.",
            "One night the robots stopped obeying. \nWe did not know why, so we shut VEGA down.",
            "I still wonder if it was to blame... \nor if it was the one holding them back.");
    public static final String TOMAS = "Tomas";
    public static final List<String> TOMAS_DIALOGUES = List.of(
            "The servers are still running, but \nthe big one has been asleep for years.",
            "That orange light? Standby. \nIt means nothing. I think.",
            "Do not touch the cables, please. \nThe blue one bites.");
    /** The artificial intelligence of the laboratory. */
    public static final String VEGA = "VEGA";
    public static final List<String> VEGA_SCREEN = List.of(
            "V.E.G.A.  Artificial intelligence. \nStatus: DEACTIVATED.",
            "The face on the glass has its eyes closed. \nOnly a small orange light blinks.",
            "Last entry: \"They will not listen to me \nany more. Please, do not turn me o\"");
    /** %d how many. */
    public static final String BOTTLES_ASKED = "I am Bruno, and I make useful things. \nBring me %d empty bottles and you will \nsee what comes out of them.";
    /** %d how many he wants, %d how many the player has. */
    public static final String BOTTLES_REMINDER = "I need %d empty bottles. You have %d. \nThere are some lying about the village.";
    /** %d how many. */
    public static final String BOTTLES_THANKS = "Perfect! A rag, some fuel... \nTake %d molotovs. Throw them with Q, \nand not in my workshop!";
    public static final String LAPTOP = "Laptop";
    public static final String MAGIC_BOOK = "Magic Book";
    public static final String MAGIC_BOOK_DESCRIPTION = "The old man in the \nsquare wants it back.";
    public static final String MERCHANT_GREETING = "You found me! He he. \nI have some good stuff. \nDo you want to trade?";
    public static final String GREEN_SLIME = "Green Slime";
    public static final String ZOMBIE = "Zombie";
    public static final String ROBOT = "Robot";
    public static final String BANDIT = "Bandit";
    public static final String SOLDIER = "Soldier";
    public static final String SWIMMING = "You are swimming: no weapons in the water.";
    public static final String RAIN_STARTS = "It starts to rain.";
    public static final String RAIN_STOPS = "The rain stops.";
    public static final String HACK_NO_PHONE = "You need a phone to hack.";
    /** The key that takes out the phone, shown over a robot in reach. */
    public static final String HACK_KEY = "H";
    public static final String HACK_LOCKED = "Phone locked: %d s";
    public static final String HACK_ON_GUARD = "It has seen you! Knock it out first.";
    public static final String HACK_NOTHING_NEAR = "Get closer to a robot, from behind.";
    public static final String ALLY_DESTROYED = "Your robot has been destroyed!";
    public static final String HACK_LOST = "Connection lost.";
    public static final String HACK_FAILED = "Access denied!";
    public static final String HACK_DONE = "Hacked!";
    public static final String HACK_NO_PLACE = "It cannot go there.";
    public static final String REPAIR_NOT_NEEDED = "Your robot is not damaged.";
    public static final String REPAIR_TOO_FAR = "Get closer to your robot to repair it.";
    /** %d charges. */
    public static final String REPAIR_NO_CHARGES = "You need %d laser charges to repair it.";
    public static final String HACK_MENU_TITLE = "ROBOT FOUND";
    public static final List<String> HACK_MENU = List.of("Hack", "Put away");
    public static final String HACK_TITLE = "LINE UP THE SIGNAL";
    public static final String HACK_HELP = "[Enter] when it is in the middle";
    /** %d: how many mistakes are still forgiven. */
    public static final String HACK_TRIES = "Mistakes left: %d";
    public static final String TERMINAL_TITLE = "ROBOT TERMINAL - FIND THE PASSWORD";
    public static final String TERMINAL_HELP = "One of the words is the password. Each try says how many letters are right, in their place."
            + "\nSigns between < > take away a wrong word.    [WASD] Move   [Enter] Choose   [Esc] Leave";
    public static final String TERMINAL_ADDRESS = "%04X";
    public static final String TERMINAL_TRIED = "> %s";
    /** Letters in their place, of all the letters. */
    public static final String TERMINAL_MATCH = "%d of %d letters right";
    public static final String TERMINAL_REMOVED = "Wrong word removed";
    /** Five letters each, like one another, so each wrong one tells something. */
    public static final List<String> PASSWORDS = List.of("LASER", "LAYER", "LATER", "WATER", "POWER", "TOWER", "TIGER",
            "RIVER", "ROBOT", "MOTOR", "METAL", "MEDAL", "PEDAL", "PANEL", "CABLE", "TABLE", "PLATE", "SLATE",
            "STATE", "STONE", "PHONE", "SPARK", "SHARK", "START");
    public static final String HACK_CHOOSE = "HACKED - ORDERS";
    public static final String HACK_PLACE_HELP = "[WASD] Choose the place   [Enter] Go   [Esc] Cancel";
    public static final Map<HackOrder, String> HACK_ORDERS = Map.of(
            HackOrder.PROTECT, "Protect me",
            HackOrder.ATTACK, "Attack the enemies",
            HackOrder.GO_TO, "Go to a place",
            HackOrder.EXPLORE, "Explore",
            HackOrder.REPAIR, "Repair (5 charges)",
            HackOrder.WORK, "Work (truck, mine)",
            HackOrder.SHUT_DOWN, "Shut down",
            HackOrder.BLOW_UP, "Blow up on an enemy");
    public static final String ZOMBIE_GETS_UP = "The zombie gets back up!";
    public static final Map<BodyPart, String> ZOMBIE_LOSES = Map.of(
            BodyPart.HEAD, "Headshot! It won't get up again.",
            BodyPart.LEFT_ARM, "The zombie loses an arm!",
            BodyPart.RIGHT_ARM, "The zombie loses an arm!",
            BodyPart.LEGS, "The zombie loses its legs!");
    public static final String MONEY_STOLEN = "The bandit stole $%d!";

    // ------------------------------------------------------------------
    // Items: name and description
    // ------------------------------------------------------------------
    public static final String AXE = "Woodcutter's Axe";
    public static final String AXE_DESCRIPTION = "A bit rusty but still \ncan cut some trees.";
    public static final String PICKAXE = "Pickaxe";
    public static final String PICKAXE_DESCRIPTION = "Breaks rocks into \nsmall stones.";
    public static final String CHAINSAW = "Chainsaw";
    public static final String CHAINSAW_DESCRIPTION = "Loud and fast: \ntrees fall in no time.";
    public static final String CHAINSAW_OVERHEATED = "The chainsaw overheated!";
    public static final String CHAINSAW_HOT = "Too hot! Let it cool down.";
    public static final String STONE = "Stone";
    public static final String BULLET = "Bullet";
    public static final String PISTOL = "Pistol";
    public static final String PISTOL_DESCRIPTION = "One shot each time \nyou press Enter.";
    public static final String MACHINE_GUN = "Machine Gun";
    public static final String MACHINE_GUN_DESCRIPTION = "Hold Enter to keep \nshooting. Heavy.";
    public static final String LASER_GUN = "Laser Gun";
    public static final String LASER_GUN_DESCRIPTION = "Uses batteries. \nBlows up robots.";
    public static final String BATTERY = "Battery";
    public static final String BATTERY_DESCRIPTION = "%d shots of the \nlaser gun.";
    public static final String CHARGES_GAINED = "Got %d laser charges!";
    public static final String DEER = "Deer";
    public static final String DEER_NOISE = "!";
    public static final String CHICKEN = "Hen";
    public static final String CHICKEN_NOISE = "Cluck, cluck!";
    public static final String DOG = "Dog";
    public static final String DOG_NOISE = "Woof, woof!";
    public static final String CAT = "Cat";
    public static final String CAT_NOISE = "Meow!";
    public static final String COW = "Cow";
    public static final String COW_NOISE = "Mooooo!";
    public static final String SHEEP = "Sheep";
    public static final String SHEEP_NOISE = "Baaaa!";
    public static final String WOLF = "Wolf";
    public static final String WOLF_NOISE = "Awoooooo!";
    /** %d the life it gives back. */
    public static final String FOOD_DESCRIPTION = "Something to eat. \nLife +%d.";
    /** %s what it is, %d the life it gave back. */
    public static final String FOOD_EATEN = "%s: tasty! \nLife +%d.";
    public static final String NOT_HUNGRY = "You are not hungry. \nKeep it for later.";
    public static final String PELT = "Wolf pelt";
    public static final String PELT_DESCRIPTION = "Warm and thick. Any \nmerchant pays for it.";
    public static final String MAP_MINE = "Gold mine";
    public static final String MAP_LABORATORY = "Laboratory";
    public static final String ORE_DESCRIPTION = "From the mine. Any \nmerchant pays for it.";
    public static final String ROBOT_MINES = "Digging. This is what I was built for!";
    public static final String ROBOT_MINED = "Not a vein left. Coming back.";
    /** %s what it brings. */
    public static final String ROBOT_GIVES = "The robot gives you: %s";
    public static final String TRUCK = "Old truck";
    public static final String PART_DESCRIPTION = "For the old truck, south \nof the village.";
    public static final String TRUCK_NEEDS = "An old pickup. With some work it would run.\nIt still needs: %s.\n%s";
    public static final String TRUCK_HINT = "A robot could look for the parts (phone, H).";
    public static final String REPAIRING = "Repairing the truck...";
    public static final String REPAIRING_TOGETHER = "The robot helps: twice as fast!";
    public static final String PART_FITTED = "%s: in its place!";
    public static final String TRUCK_FIXED = "Cough, cough... vroooom!\nThe truck runs! Press Enter by its side\nto drive it.";
    public static final String DRIVING_HELP = "Drive with WASD. Enter: get out";
    public static final String NO_ROOM_TO_GET_OUT = "There is no room to get out here!";
    public static final String ROBOT_FETCHES = "Looking for truck parts. Beep!";
    public static final String ROBOT_FOUND = "%s found. Strong arms!";
    public static final String ROBOT_FETCHED = "No parts left to bring. Coming back.";
    public static final String LIQUOR = "Liquor";
    public static final String LIQUOR_DESCRIPTION = "A heart back... but do \nnot drink too much.";
    public static final String CIGARETTE = "Cigarette";
    public static final String CIGARETTE_DESCRIPTION = "+2 mana, for half \na heart.";
    public static final String MUSHROOM = "Odd Mushroom";
    public static final String MUSHROOM_DESCRIPTION = "Mana comes back. \nYou will see things...";
    public static final String THREW_UP = "You drank too much!";
    public static final String SELL_BOTTLE = "Bottle";
    public static final String BOTTLE_SOLD = "An empty bottle: $%d.\nYou have %d left.";
    public static final String SHOTGUN = "Shotgun";
    public static final String SHOTGUN_DESCRIPTION = "Five pellets at once. \nOnly good up close.";
    public static final String SHELLS = "Shells";
    public static final String SHELLS_DESCRIPTION = "12 for the shotgun.";
    public static final String HOLLOW_ROUNDS = "Hollow Points";
    public static final String HOLLOW_ROUNDS_DESCRIPTION = "15 deadlier bullets. \nChoose them with X.";
    public static final String FIRE_ROUNDS = "Fire Bullets";
    public static final String FIRE_ROUNDS_DESCRIPTION = "10 that set things on \nfire. Press X.";
    public static final String BLAST_ROUNDS = "Blast Bullets";
    public static final String BLAST_ROUNDS_DESCRIPTION = "6 that blow up. Keep \nyour distance! Press X.";
    public static final String SHOCK_ROUNDS = "Shock Bullets";
    public static final String SHOCK_ROUNDS_DESCRIPTION = "10 that stun. Bad for \nrobots. Press X.";
    public static final String ROUNDS_GAINED = "Got %d %s!";
    public static final String COMMON_ROUNDS = "common bullets";
    public static final String ROUNDS_LOADED = "Loaded: %s";
    public static final String NO_ROUNDS_FOR_IT = "That takes no other bullets.";
    public static final String WEAPON_KIT = "Weapon Kit";
    public static final String WEAPON_KIT_DESCRIPTION = "Improves the weapon \nin hand, up to +3.";
    public static final String WEAPON_IMPROVED = "Parts, oil and patience...\nYour %s is now %s!";
    public static final String WEAPON_AT_ITS_BEST = "Your %s cannot get any better.\nTry with another weapon in hand.";
    public static final String VERA = "Vera";
    public static final String VERA_GREETING = "Name's Vera. I fix guns, and I make\nthem meaner. Mind the red bullets:\nthey do not care who is close.";
    public static final String AMMO_BOX = "Ammo Box";
    public static final String AMMO_BOX_DESCRIPTION = "%d bullets for the \npistol or machine gun.";
    public static final String BULLETS_GAINED = "Got %d bullets!";
    public static final String BOTTLE = "Empty Bottle";
    public static final String BOTTLES_GAINED = "Got %d empty bottles!";
    public static final String BOTTLE_GAINED = "Got an empty bottle!";
    public static final String BOTTLE_PACK = "Bottle Pack";
    public static final String GRENADE = "Grenade";
    public static final String GRENADES = "Grenades";
    public static final String GRENADES_DESCRIPTION = "Three. Throw with [E] \nand run!";
    public static final String GRENADES_GAINED = "You got %d grenades!";
    public static final String MOLOTOV = "Molotov";
    public static final String MOLOTOVS = "Molotovs";
    public static final String MOLOTOVS_DESCRIPTION = "Three. Throw with [Q]: \nthe ground burns.";
    public static final String MOLOTOVS_GAINED = "You got %d molotovs!";
    public static final String FLAMES = "Fire";
    public static final String BOTTLE_PACK_DESCRIPTION = "Five empty bottles: \nthrow (B) to daze.";
    public static final String STONES_GAINED = "Got %d stones!";
    public static final String BLUE_SHIELD = "Blue Shield";
    public static final String BLUE_SHIELD_DESCRIPTION = "A shiny blue shield.";
    public static final String WOOD_SHIELD = "Wood Shield";
    public static final String WOOD_SHIELD_DESCRIPTION = "Made by wood.";
    public static final String NORMAL_SWORD = "Normal Sword";
    public static final String NORMAL_SWORD_DESCRIPTION = "An old sword.";
    public static final String KEY = "Key";
    public static final String KEY_DESCRIPTION = "It opens a door.";
    public static final String RED_POTION = "Red Potion";
    /** %d hearts it fills. */
    public static final String RED_POTION_DESCRIPTION = "Fills %d hearts.";
    public static final String BLUE_POTION = "Blue Potion";
    /** %d seconds the speed lasts. */
    public static final String BLUE_POTION_DESCRIPTION = "Speed tonic: run twice \nas fast for %d seconds.";
    public static final String BOOTS = "Silent Boots";
    public static final String BOOTS_DESCRIPTION = "Soldiers and robots \nnotice you later.";
    public static final String BOOTS_ON = "Your steps make no noise.";
    public static final String BOOTS_OFF = "You take off the silent boots.";
    public static final String VEST = "Bulletproof Vest";
    /** %d shots it stops. */
    public static final String VEST_DESCRIPTION = "Put it on: it stops \n%d shots.";
    public static final String VEST_TORN = "Your vest is torn apart!";
    public static final String VEST_REPLACED = "Vest torn: you put on another one.";
    public static final String PHONE = "Phone";
    public static final String PHONE_DESCRIPTION = "Go up to a robot from \nbehind and press [H].";
    public static final String FLASHLIGHT = "Flashlight";
    public static final String FLASHLIGHT_DESCRIPTION = "Lights up the night. \nZombies fear it.";
    public static final String MEDKIT = "Medkit";
    public static final String MONEY_CARD = "Money Card";
    public static final String MEDKIT_DESCRIPTION = "Fills all your hearts.";
    public static final String LIFE_FILLED = "Life full!";
    public static final String MEDKIT_USED = "You use the medkit!\nYour life is full again.";
    public static final String LIFE_ALREADY_FULL_MEDKIT = "Your health is fine!\nKeep the medkit for later.";
    public static final String CHEST = "Chest";
    public static final String DOOR = "Door";
    public static final String SAVE_POINT = "Old Computer";
    /** %d: the slot number. */
    public static final String SAVE_QUESTION = "Save your progress\nin Game %d?";
    /** %d: the slot number. */
    public static final String OVERWRITE_QUESTION = "Overwrite Game %d?\nThe game saved there\nwill be replaced.";
    public static final String GAME_SAVED = "Checkpoint saved.";
    public static final String LOAD_TITLE = "Load Game";
    public static final String SAVE_TITLE = "Save Game";
    /** %d: the slot number. */
    public static final String SLOT_NAME = "Game %d";
    public static final String SLOT_EMPTY = "Empty";
    public static final String SLOT_DAMAGED = "Damaged save";
    /** Time played, level and map. */
    public static final String SLOT_DETAILS = "Time %s    Level %d    %s";
    public static final String MAP_WORLD = "World";
    public static final String MAP_INTERIOR = "House";
    public static final String SAVE_FAILED = "The game could not be saved.";
    public static final String BRONZE_COIN = "Bronze Coin";
    public static final String BANKNOTE = "Banknote";
    public static final String CASH_BUNDLE = "Wad of Cash";
    public static final String HEART = "Heart";
    public static final String MANA_CRYSTAL = "Mana Crystal";
    public static final String FIREBALL = "Fireball";
    public static final String ROCK = "Rock";
    public static final String LASER = "Laser";

    /** @return the inventory description: the name in brackets, then the text on the next line */
    // ------------------------------------------------------------------
    // Lines said out loud, in a bubble over the head
    // ------------------------------------------------------------------

    public static final List<String> SOLDIER_LINES = List.of("Halt! Hands up!", "Freeze or we shoot!",
            "Target spotted!", "We'll catch you!", "Open fire!", "Nowhere to run!");
    public static final List<String> ZOMBIE_LINES = List.of("Brains...", "I want to eat brains!",
            "Hungry... human...", "Fresh meat...", "Grrraaah!", "Come here... tasty...");
    public static final List<String> ROBOT_LINES = List.of("Hunter mode: ON. Beep.", "Target acquired. Bip bop.",
            "Scanning human... 0101!", "Bzzt! Hunting mode.", "Resistance is futile. Beep.");
    public static final List<String> BANDIT_LINES = List.of("Your money or your life!", "Give me your coins!",
            "Nice wallet you got there!", "Easy money, hehe!");
    public static final List<String> STUNNED_LINES = List.of("Ouch!", "@#$%!", "I see stars...", "My head...");
    public static final List<String> DIZZY_LINES = List.of("Zzz...", "So sleepy...", "Hic! Zzz...", "Mommy...?");
    public static final String BANDIT_STOLE = "Thanks for the money, sucker!";
    public static final String ROBOT_SELF_DESTRUCT = "Self-destruct! Beep. Beep. Beep!";
    public static final String EXPLOSION = "Explosion";
    public static final String ROBOT_CONNECTED = "Unknown device... connecting...";
    public static final String ROBOT_INTRUDER = "Intruder! Intruder!";
    public static final String ROBOT_SHUTS_DOWN = "Shutting... down...";
    public static final String ROBOT_OVERLOAD = "Overload! 3... 2... 1...";
    public static final String ROBOT_BOMB = "Overload! Hugs for everyone!";
    public static final String ROBOT_PROTECTS = "Protecting you. Beep.";
    public static final String ROBOT_ATTACKS = "Attack mode: ON. Bzzt!";
    public static final String ROBOT_EXPLORES = "Exploring. I will draw you a map!";
    public static final String ROBOT_EXPLORED = "Nothing left to explore. Coming back.";
    public static final String ROBOT_TIRED = "Badly damaged! Coming back.";
    public static final String ROBOT_GOES = "On my way.";
    public static final String ROBOT_REPAIRING = "Repairing... that tickles. Beep.";
    public static final String ROBOT_REPAIRED = "Good as new! Thank you, friend.";
    public static final String ROBOT_ALLY = "Hello, friend. Protecting you.";
    public static final String ROBOT_NOT_DIZZY = "Error 404: sleep not found. Beep.";
    public static final List<String> NO_BULLETS_LINES = List.of("F***! Out of bullets!", "Damn! I need bullets!",
            "Click?! Seriously? No ammo!", "No bullets... I need money!");
    public static final List<String> DRUNK_LINES = List.of("*hic* Good stuff!", "The floor... is moving?",
            "I love you all, *hic*!", "One more and I go home.");
    public static final List<String> SICK_LINES = List.of("BLUUURGH...", "Never again...", "Oh no, oh no...");
    public static final List<String> SMOKING_LINES = List.of("I should quit...", "Much better.", "*cough* *cough*");
    public static final List<String> VISION_LINES = List.of("Whoa... the colours!", "Why is that tree smiling?",
            "I can hear the grass.");
    public static final List<String> NO_SHELLS_LINES = List.of("No shells left!", "Damn! The shotgun is empty!",
            "Click... I need shells!");
    public static final List<String> NO_CHARGE_LINES = List.of("Out of battery!", "The laser is dead!",
            "I need a battery... a robot should have one.");
    public static final List<String> LAST_ONE_LINES = List.of("Damn, that was the last one!",
            "No more of these... I need money!", "F***! I'm out of them!");

    /**
     * @param lines  what may be said, not empty
     * @param random picks one, not null
     * @return one of the lines, at random
     */
    public static String pick(List<String> lines, RandomGenerator random) {
        return lines.get(random.nextInt(lines.size()));
    }

    public static String itemDescription(String name, String text) {
        return "[" + name + "]\n" + text;
    }

    // ------------------------------------------------------------------
    // Errors shown to the player
    // ------------------------------------------------------------------
    public static final String ERROR_TITLE = "Game error";
    /** %s the error. */
    public static final String CRASH_MESSAGE = "The game crashed:\n%s\n\nSee the console for the full error.";

    /** @return the name of the map with that index, as the list of saved games shows it */
    public static String mapName(int map) {
        if (map == GameMap.GOLD_MINE.ordinal()) {
            return MAP_MINE;
        }
        if (map == GameMap.LABORATORY.ordinal()) {
            return MAP_LABORATORY;
        }
        return map == GameMap.WORLD.ordinal() ? MAP_WORLD : MAP_INTERIOR;
    }

    /**
     * @param round the bullets just chosen, not null
     * @return the message that says so
     */
    public static String roundsLoaded(Ammo round) {
        return ROUNDS_LOADED.formatted(switch (round) {
            case SHELL -> SHELLS;
            case HOLLOW_POINT -> HOLLOW_ROUNDS;
            case INCENDIARY -> FIRE_ROUNDS;
            case EXPLOSIVE -> BLAST_ROUNDS;
            case SHOCK -> SHOCK_ROUNDS;
            default -> COMMON_ROUNDS;
        });
    }

    /** @return what something to eat is called, never null */
    public static String mealName(Meal meal) {
        return meal == Meal.MEAT ? "Meat" : "Egg";
    }

    /** @return what a mineral is called, never null */
    public static String oreName(Ore ore) {
        return switch (ore) {
            case GOLD -> "Gold nugget";
            case SILVER -> "Silver ore";
            case RUBY -> "Ruby";
        };
    }

    /** @return what a part of the truck is called, never null */
    public static String partName(CarPart part) {
        return switch (part) {
            case WHEEL -> "Wheel";
            case ENGINE -> "Engine";
            case FUEL -> "Fuel can";
        };
    }

    /**
     * @param truck how it is, not null
     * @return what it still needs
     */
    public static String truckNeeds(TruckState truck) {
        String parts = Stream.of(CarPart.values()).filter(part -> truck.missing(part) > 0)
                .map(part -> truck.missing(part) + " x " + partName(part).toLowerCase(Locale.ROOT))
                .collect(Collectors.joining(", "));
        return TRUCK_NEEDS.formatted(parts, TRUCK_HINT);
    }
}
