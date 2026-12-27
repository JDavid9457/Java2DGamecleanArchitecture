package domain.usecase.monster;

import domain.usecase.entity.ParticleStyle;
import domain.usecase.text.GameText;

/** A machine that is switched off: a last word, a few sparks, and it blinks away without blowing up. */
public class ShutDownDeath implements DeathStyle {

    private static final int STILL_FRAMES = 50;
    private static final int SPARKS_EVERY = 16;
    private static final ParticleStyle SPARKS = new ParticleStyle(0x8FD3FF, 4, 1, 16);

    @Override
    public boolean advance(Monster dying, int frame) {
        if (frame == 1) {
            dying.speech().say(GameText.ROBOT_SHUTS_DOWN);
        }
        if (frame <= STILL_FRAMES && frame % SPARKS_EVERY == 1) {
            dying.burst(SPARKS);
        }
        return frame > STILL_FRAMES + BlinkDeath.FRAMES;
    }

    @Override
    public boolean hides(int frame) {
        return frame > STILL_FRAMES && BlinkDeath.isOff(frame - STILL_FRAMES);
    }
}
