package domain.usecase.object;

import domain.model.geometry.Box;
import domain.model.text.gateway.PhraseRepository;

/**
 * Something that has a place on a map: a character, an item, a projectile, a
 * tree... Only where it is and what part of it is solid; what it does is up
 * to each kind.
 */
public abstract class WorldObjectUseCase {

    // Solid area of an object that does not define its own: the whole tile
    private static final int DEFAULT_SOLID_SIZE = 48;

    protected PhraseRepository name;
    protected int worldX;
    protected int worldY;
    // Part of the sprite that collides, relative to (worldX, worldY)
    protected Box solidArea = new Box(0, 0, DEFAULT_SOLID_SIZE, DEFAULT_SOLID_SIZE);
    protected boolean solid = false;

    /**
     * @return the name shown in messages, in the language of the game now ("Green Slime"); null for things without one
     */
    public String name() {
        return name == null ? null : name.text();
    }

    /** @return pixels from the left edge of the map */
    public int worldX() {
        return worldX;
    }

    /** @return pixels from the top edge of the map */
    public int worldY() {
        return worldY;
    }

    /** Puts it there, in pixels from the top left corner of the map. */
    public void moveTo(int x, int y) {
        worldX = x;
        worldY = y;
    }

    /** Moves it that many pixels from where it is. */
    public void moveBy(int dx, int dy) {
        worldX += dx;
        worldY += dy;
    }

    /**
     * What decides who is drawn in front: the lower on the screen, the later.
     *
     * @return by default, its top edge in pixels from the top of the map
     */
    public int depth() {
        return worldY;
    }

    /** @return true if nobody can walk through it (doors, the computer) */
    public boolean isSolid() {
        return solid;
    }

    /** The solid area in world coordinates. */
    public Box solidBoxInWorld() {
        return solidArea.movedBy(worldX, worldY);
    }
}
