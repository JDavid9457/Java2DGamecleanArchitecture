package domain.usecase.monster;

import domain.contracts.DeathStyle;
import domain.usecase.entity.Entity;

/** The plain way: it blinks for a moment and disappears. */
public class BlinkDeath implements DeathStyle {

    /** Frames it lasts. */
    static final int FRAMES = Entity.DYING_TOTAL_FRAMES;

    @Override
    public boolean advance(Monster dying, int frame) {
        return frame > FRAMES;
    }

    @Override
    public boolean hides(int frame) {
        return isOff(frame);
    }

    /** @return true if something that blinks is not seen that many frames after it began, &gt;= 1 */
    static boolean isOff(int frame) {
        return Entity.blinksOffAt(frame);
    }
}
