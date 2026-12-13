package domain.model.geometry;

import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Where an entity faces or moves. Replaces the "up"/"down"/"left"/"right"
 * strings. Screen coordinates: x grows to the right, y grows downwards.
 */
public enum Direction {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    private final int dx;
    private final int dy;

    Direction(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    /** @return -1, 0 or 1: how x changes when moving one step this way */
    public int dx() {
        return dx;
    }

    /** @return -1, 0 or 1: how y changes when moving one step this way */
    public int dy() {
        return dy;
    }

    /** @return the opposite direction (an NPC turns this way to face the player) */
    public Direction opposite() {
        switch (this) {
            case UP:
                return DOWN;
            case DOWN:
                return UP;
            case LEFT:
                return RIGHT;
            default:
                return LEFT;
        }
    }

    /**
     * The direction that best points along a step, using the longer of its two sides
     * (a tie goes to left or right).
     *
     * @param dx how far to the right (negative: to the left)
     * @param dy how far down (negative: up)
     * @return the direction closest to that step; RIGHT for no step at all
     */
    public static Direction toward(int dx, int dy) {
        if (Math.abs(dx) >= Math.abs(dy)) {
            return dx >= 0 ? RIGHT : LEFT;
        }
        return dy > 0 ? DOWN : UP;
    }

    /**
     * @param random source of randomness, not null
     * @return one of the four directions, each with the same probability
     * @throws NullPointerException if random is null
     */
    public static Direction random(RandomGenerator random) {
        Objects.requireNonNull(random, "random");
        Direction[] all = values();
        return all[random.nextInt(all.length)];
    }
}
