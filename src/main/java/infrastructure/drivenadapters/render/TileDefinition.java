package infrastructure.drivenadapters.render;

import java.util.Objects;

/**
 * One kind of tile: the number that stands for it in the map files, its image
 * in /res/tiles/, whether it blocks the way and whether it is water.
 *
 * @param number tile number in the map files, &gt;= 0
 * @param image  image name without folder or extension, not blank
 * @param solid  true if entities cannot walk through it
 * @param water  true if it is water: the player can swim through it
 */
public record TileDefinition(int number, String image, boolean solid, boolean water) {

    /** A tile that is not water. */
    public TileDefinition(int number, String image, boolean solid) {
        this(number, image, solid, false);
    }

    /**
     * @throws IllegalArgumentException if number is negative or image is blank
     * @throws NullPointerException     if image is null
     */
    public TileDefinition {
        Objects.requireNonNull(image, "image");
        if (number < 0) {
            throw new IllegalArgumentException("number must be >= 0: " + number);
        }
        if (image.isBlank()) {
            throw new IllegalArgumentException("image must not be blank");
        }
    }
}
