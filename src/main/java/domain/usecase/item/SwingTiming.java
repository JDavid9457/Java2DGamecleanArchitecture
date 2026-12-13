package domain.usecase.item;

import domain.model.validation.Preconditions;

/**
 * How long a swing takes, in frames (60 a second): first the weapon is
 * raised or held ready, then it hits until the swing ends.
 *
 * @param windUpFrames frames before it hits, &gt;= 1
 * @param endFrame     frame the swing ends on, &gt; windUpFrames
 */
public record SwingTiming(int windUpFrames, int endFrame) {

    /** A sword or an axe: quick. */
    public static final SwingTiming NORMAL = new SwingTiming(5, 25);

    /** @throws IllegalArgumentException if windUpFrames &lt; 1 or endFrame &lt;= windUpFrames */
    public SwingTiming {
        Preconditions.requirePositive(windUpFrames, "windUpFrames");
        if (endFrame <= windUpFrames) {
            throw new IllegalArgumentException("endFrame must come after the wind up: " + endFrame);
        }
    }
}
