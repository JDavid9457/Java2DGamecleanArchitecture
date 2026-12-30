package domain.model.game;

/**
 * The maps of the game. The ordinal is the map index used by the world
 * (WORLD = 0, INTERIOR = 1).
 */
public enum GameMap {
    WORLD("world"),
    INTERIOR("interior01"),
    /** The house with the red roof, in the village. */
    HOUSE_FAMILY("house_family"),
    /** The house with the blue roof: the old man's. */
    HOUSE_OLD_MAN("house_old_man"),
    /** The house with the green roof: the workshop. */
    HOUSE_WORKSHOP("house_workshop"),
    /** North of the village, under the hill: always dark. */
    GOLD_MINE("gold_mine"),
    /** The big white building of the fenced town: laboratories, servers and a switched off intelligence. */
    LABORATORY("laboratory"),
    /** The house with the red roof of the fenced town: whoever looks after the animals. */
    TOWN_FARM("town_farm"),
    /** The house with the blue roof of the fenced town: the guard of the gate. */
    TOWN_COTTAGE("town_cottage"),
    /** In the forest where the plane fell: whoever took the player in. */
    ROGELIO_REFUGE("rogelio_refuge"),
    /** Under the fenced town, and nobody there knows: where the leak that made the zombies began. */
    LEAK_LAB("leak_lab"),
    /** In the fenced town: something hot to eat. */
    RESTAURANT("restaurant"),
    /** In the meadow west of the north road: only the robots that took care of people are left. */
    HOSPITAL("hospital"),
    /** Where weapons are sold and improved, in the village. */
    ARMORY("armory");

    private final String fileName;

    GameMap(String fileName) {
        this.fileName = fileName;
    }

    /** @return the name of the map file, without folder or extension */
    public String fileName() {
        return fileName;
    }

    /**
     * @param index map index, 0..values().length - 1
     * @return the map with that index
     * @throws IllegalArgumentException if there is no map with that index
     */
    public static GameMap byIndex(int index) {
        GameMap[] maps = values();
        if (index < 0 || index >= maps.length) {
            throw new IllegalArgumentException("No map with index " + index);
        }
        return maps[index];
    }
}
