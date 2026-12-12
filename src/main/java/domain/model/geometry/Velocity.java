package domain.model.geometry;

/**
 * How far something moves per frame on each axis, in units of its speed.
 * Immutable.
 *
 * @param dx horizontal change (negative = left)
 * @param dy vertical change (negative = up)
 */
public record Velocity(int dx, int dy) {

    /** @return the same velocity, one unit faster downwards (gravity) */
    public Velocity withGravity() {
        return new Velocity(dx, dy + 1);
    }
}
