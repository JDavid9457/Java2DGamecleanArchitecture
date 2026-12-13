package domain.model.character;

import domain.model.validation.Preconditions;

/**
 * Something that lasts a while and then wears off, like the speed of a
 * tonic. Starting it again while it lasts starts the time over.
 */
public final class TimedEffect {

    private int length = 1;
    private int framesLeft;

    /**
     * @param frames how long it lasts (60 a second), &gt;= 1
     * @throws IllegalArgumentException if frames is less than 1
     */
    public void start(int frames) {
        length = Preconditions.requirePositive(frames, "frames");
        framesLeft = frames;
    }

    /** One frame passes. */
    public void tick() {
        if (framesLeft > 0) {
            framesLeft--;
        }
    }

    /** Ends it at once (a new game). */
    public void stop() {
        framesLeft = 0;
    }

    /** True while it lasts. */
    public boolean isActive() {
        return framesLeft > 0;
    }

    /** @return how much of it is left: 1 just started, 0 worn off */
    public double left() {
        return (double) framesLeft / length;
    }
}
