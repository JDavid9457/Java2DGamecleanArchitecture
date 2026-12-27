package domain.usecase.monster;

import domain.usecase.entity.Entity;

/** The plain way: it blinks for a moment and disappears. */
public class BlinkDeath implements DeathStyle {

    @Override
    public boolean advance(Monster dying, int frame) {
        return frame > Entity.DYING_TOTAL_FRAMES;
    }

    @Override
    public boolean hides(int frame) {
        return Entity.blinksOffAt(frame);
    }
}
