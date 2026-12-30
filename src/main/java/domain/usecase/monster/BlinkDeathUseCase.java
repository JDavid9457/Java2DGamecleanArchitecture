package domain.usecase.monster;

import domain.usecase.monster.gateway.DeathStyle;
import domain.usecase.entity.EntityUseCase;

/** The plain way: it blinks for a moment and disappears. */
public class BlinkDeathUseCase implements DeathStyle {

    /** Frames it lasts. */
    static final int FRAMES = EntityUseCase.DYING_TOTAL_FRAMES;

    @Override
    public boolean advance(MonsterUseCase dying, int frame) {
        return frame > FRAMES;
    }

    @Override
    public boolean hides(int frame) {
        return isOff(frame);
    }

    /** @return true if something that blinks is not seen that many frames after it began, &gt;= 1 */
    static boolean isOff(int frame) {
        return EntityUseCase.blinksOffAt(frame);
    }
}
