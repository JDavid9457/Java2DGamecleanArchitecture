package domain.usecase.entity;

/**
 * How an entity is dazed, and for how long: knocked out (asleep, it does not
 * move or attack: a stone or a parry) or dizzy (it stands still too, with its
 * head spinning: a bottle). A new daze replaces the one it had.
 */
public final class DazeUseCase {

    /** The kinds of daze. */
    public enum Kind { NONE, KNOCKED_OUT, DIZZY }

    private Kind kind = Kind.NONE;
    private int framesLeft;

    /**
     * @param frames how long, &gt;= 0 (0 wakes it up)
     * @throws IllegalArgumentException if frames is negative
     */
    public void knockOut(int frames) {
        start(Kind.KNOCKED_OUT, frames);
    }

    /**
     * @param frames how long, &gt;= 0 (0 clears the head)
     * @throws IllegalArgumentException if frames is negative
     */
    public void makeDizzy(int frames) {
        start(Kind.DIZZY, frames);
    }

    private void start(Kind newKind, int frames) {
        if (frames < 0) {
            throw new IllegalArgumentException("Daze frames must not be negative: " + frames);
        }
        kind = frames == 0 ? Kind.NONE : newKind;
        framesLeft = frames;
    }

    /** One frame passes: when the time is up it is fine again. */
    public void tick() {
        if (framesLeft > 0) {
            framesLeft--;
        }
        if (framesLeft == 0) {
            kind = Kind.NONE;
        }
    }

    /** @return how it is dazed now */
    public Kind kind() {
        return kind;
    }

    /** True while knocked out or dizzy. */
    public boolean isDazed() {
        return kind != Kind.NONE;
    }
}
