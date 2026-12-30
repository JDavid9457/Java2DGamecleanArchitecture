package domain.model.item;

import domain.model.geometry.Direction;

/**
 * Where the shots of a gun come out, in pixels from the middle of the tile of whoever holds it.
 *
 * @param side   how far ahead it is when they aim to one side, &gt;= 0
 * @param height how far above the middle of the tile it is when they aim to one side
 * @param up     how far ahead it is when they aim up, &gt;= 0
 * @param down   how far ahead it is when they aim down
 */
public record Muzzle(int side, int height, int up, int down) {

    /** What is thrown by hand, or comes out of a body: from the middle of the tile. */
    public static final Muzzle NONE = new Muzzle(0, 0, 0, 0);

    // Seen from the front or from behind, the gun is held a little to the right
    private static final int ASIDE = 3;

    /** @return how far ahead the shot starts that way, in pixels */
    public int ahead(Direction aim) {
        return switch (aim) {
            case UP -> up;
            case DOWN -> down;
            default -> side;
        };
    }

    /** @return how many pixels to the right of its path the shot is seen */
    public int shiftX(Direction aim) {
        return this == NONE || aim.dy() == 0 ? 0 : ASIDE;
    }

    /** @return how many pixels below its path the shot is seen; negative if it is above */
    public int shiftY(Direction aim) {
        return aim.dy() == 0 ? -height : 0;
    }
}
