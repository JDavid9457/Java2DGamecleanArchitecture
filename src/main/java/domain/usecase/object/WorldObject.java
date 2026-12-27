package domain.usecase.object;

import domain.model.geometry.Box;

/**
 * Something that has a place on a map: a character, an item, a projectile, a
 * tree... Only where it is and what part of it is solid; what it does is up
 * to each kind.
 */
public abstract class WorldObject {

    // Solid area of an object that does not define its own: the whole tile
    private static final int DEFAULT_SOLID_SIZE = 48;

    protected String name;
    public int worldX, worldY;
    // Part of the sprite that collides, relative to (worldX, worldY)
    public Box solidArea = new Box(0, 0, DEFAULT_SOLID_SIZE, DEFAULT_SOLID_SIZE);
    public boolean collision = false;

    /** @return the name shown in messages ("Green Slime"); null for things without one */
    public String name() {
        return name;
    }

    /** The solid area in world coordinates. */
    public Box solidBoxInWorld() {
        return solidArea.movedBy(worldX, worldY);
    }
}
