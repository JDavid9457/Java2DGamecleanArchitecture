package domain.usecase.entity;

import java.util.Objects;

import domain.model.geometry.Direction;

/**
 * The player's shield raised in front of them (Space held down). It stops
 * what comes from the side the player faces, never from the back or the
 * sides. Raised just in time, in the first {@link #PARRY_FRAMES} frames, the
 * block is a parry.
 */
public class ShieldGuardUseCase {

    /** Frames after raising the shield in which a block counts as a parry. */
    public static final int PARRY_FRAMES = 10;

    private boolean up;
    private int framesUp;

    /** Keeps the shield up one more frame; the first call raises it. */
    public void hold() {
        if (up) {
            framesUp++;
        } else {
            up = true;
            framesUp = 0;
        }
    }

    /** Lowers the shield: the next {@link #hold()} raises it again, with a new chance to parry. */
    public void lower() {
        up = false;
        framesUp = 0;
    }

    /** @return true while the shield is up */
    public boolean isUp() {
        return up;
    }

    /** @return true if the shield was raised so recently that a block now is a parry */
    public boolean isParryTime() {
        return up && framesUp < PARRY_FRAMES;
    }

    /**
     * @param facing where the player looks, not null
     * @param from   where the hit comes from, seen from the player, not null
     * @return true if the shield is up and faces the hit
     * @throws NullPointerException if facing or from is null
     */
    public boolean blocks(Direction facing, Direction from) {
        Objects.requireNonNull(facing, "facing");
        Objects.requireNonNull(from, "from");
        return up && facing == from;
    }
}
