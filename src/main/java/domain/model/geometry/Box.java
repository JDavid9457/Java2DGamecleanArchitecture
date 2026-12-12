package domain.model.geometry;

/**
 * An axis-aligned rectangle in pixels, used for solid areas and attack reach.
 * Immutable: every change returns a new box.
 *
 * @param x      left edge
 * @param y      top edge
 * @param width  &gt;= 0
 * @param height &gt;= 0
 */
public record Box(int x, int y, int width, int height) {

    /** A box with no size: it never touches anything. */
    public static final Box EMPTY = new Box(0, 0, 0, 0);

    /** @throws IllegalArgumentException if width or height is negative */
    public Box {
        if (width < 0 || height < 0) {
            throw new IllegalArgumentException("Negative size: " + width + "x" + height);
        }
    }

    /** First x to the right of the box. */
    public int right() {
        return x + width;
    }

    /** First y below the box. */
    public int bottom() {
        return y + height;
    }

    /** The same box moved dx pixels right and dy pixels down. */
    public Box movedBy(int dx, int dy) {
        return new Box(x + dx, y + dy, width, height);
    }

    /**
     * The same top-left corner with another size.
     *
     * @throws IllegalArgumentException if width or height is negative
     */
    public Box resized(int newWidth, int newHeight) {
        return new Box(x, y, newWidth, newHeight);
    }

    /**
     * @param other not null
     * @return true if both boxes have a size and share at least one pixel
     *         (touching edges do not count)
     * @throws NullPointerException if other is null
     */
    public boolean intersects(Box other) {
        if (isEmpty() || other.isEmpty()) {
            return false;
        }
        return x < other.right() && other.x < right() && y < other.bottom() && other.y < bottom();
    }

    /**
     * @return true if the point is inside the box: the left and top edges are
     *         inside, the right and bottom edges are not (like {@link #intersects})
     */
    public boolean contains(int pointX, int pointY) {
        return pointX >= x && pointX < right() && pointY >= y && pointY < bottom();
    }

    /** True if the box has no width or no height. */
    public boolean isEmpty() {
        return width == 0 || height == 0;
    }
}
