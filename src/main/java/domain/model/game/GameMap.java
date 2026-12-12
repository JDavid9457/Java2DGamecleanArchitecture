package domain.model.game;

/**
 * The maps of the game. The ordinal is the map index used by the world
 * (WORLD = 0, INTERIOR = 1).
 */
public enum GameMap {
    WORLD("worldV3"),
    INTERIOR("interior01");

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
