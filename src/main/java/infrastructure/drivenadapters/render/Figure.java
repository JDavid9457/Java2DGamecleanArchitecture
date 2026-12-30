package infrastructure.drivenadapters.render;

import java.awt.Point;
import java.awt.image.BufferedImage;

import domain.model.game.Sprite;
import domain.model.geometry.Direction;
import domain.usecase.entity.EntityUseCase;

/**
 * The pictures of people, robots and zombies: a third bigger than a tile, so
 * that they look grown up. They stand on the bottom of their tile and their
 * head stands out above it.
 */
public final class Figure {

    private static final int THIRDS = 3;

    private final int tile;
    private final int size;
    private final SpriteRepository pictures;

    /** @param tile pixels of a tile on screen, &gt;= 1 */
    public Figure(int tile) {
        this.tile = tile;
        this.size = tile + tallerThanATile(tile);
        this.pictures = new SpriteRepository(size);
    }

    /**
     * @param tile pixels of a tile on screen
     * @return how many pixels their head stands out above their tile
     */
    public static int tallerThanATile(int tile) {
        return tile / THIRDS;
    }

    /**
     * @param who  not null
     * @param tile pixels of a tile on screen
     * @return how many pixels their head stands out above their tile: none if they fit in it
     */
    public static int above(EntityUseCase who, int tile) {
        return who.isTall() ? tallerThanATile(tile) : 0;
    }

    /** @return pixels of the side of the figure standing still */
    public int size() {
        return size;
    }

    /** @return that picture at its size, never null */
    public BufferedImage image(Sprite sprite) {
        return pictures.image(sprite);
    }

    /**
     * Where to draw one of their pictures. Those longer than the figure reach
     * out towards where they face.
     *
     * @param sprite one of them, not null
     * @param facing where they face, not null
     * @param at     where their tile is on screen, not null
     * @return its top left corner
     */
    public Point corner(Sprite sprite, Direction facing, Point at) {
        int before = facing == Direction.LEFT ? sprite.width() - 1 : 0;
        int above = facing == Direction.UP ? sprite.height() - 1 : 0;
        return new Point(at.x - (size - tile) / 2 - before * size, at.y - (size - tile) - above * size);
    }
}
