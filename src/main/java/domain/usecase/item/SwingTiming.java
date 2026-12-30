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

    // Each level takes away an eighth of the swing
    private static final int EIGHTHS = 8;

    /** @throws IllegalArgumentException if windUpFrames &lt; 1 or endFrame &lt;= windUpFrames */
    public SwingTiming {
        Preconditions.requirePositive(windUpFrames, "windUpFrames");
        if (endFrame <= windUpFrames) {
            throw new IllegalArgumentException("endFrame must come after the wind up: " + endFrame);
        }
    }

    /**
     * @param level how many times it has been made faster, &gt;= 0
     * @return the same swing in less time: a frame less for each level at least, while there are any left
     */
    public SwingTiming faster(int level) {
        int saved = Math.max(level, endFrame * level / EIGHTHS);
        return new SwingTiming(windUpFrames, Math.max(windUpFrames + 1, endFrame - saved));
    }
}
