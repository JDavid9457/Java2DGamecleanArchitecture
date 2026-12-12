package domain.model.game;

import java.util.Objects;

/**
 * Which image an entity shows, and its size in tiles. Only a name: loading
 * and scaling the image is the job of the presentation layer.
 *
 * @param name   image inside /res/, without extension (for example "objects/axe"), not blank
 * @param width  width in tiles, &gt;= 1
 * @param height height in tiles, &gt;= 1
 */
public record Sprite(String name, int width, int height) {

    /**
     * @throws NullPointerException     if name is null
     * @throws IllegalArgumentException if name is blank or a size is below 1
     */
    public Sprite {
        Objects.requireNonNull(name, "name");
        if (name.isBlank() || width < 1 || height < 1) {
            throw new IllegalArgumentException("Invalid sprite: " + name + " " + width + "x" + height);
        }
    }

    /**
     * A sprite one tile wide and one tile high.
     *
     * @param name see {@link Sprite}
     */
    public static Sprite tile(String name) {
        return new Sprite(name, 1, 1);
    }
}
