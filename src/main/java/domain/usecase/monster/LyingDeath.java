package domain.usecase.monster;

import java.util.Objects;

import domain.contracts.DeathStyle;
import domain.model.game.Sprite;
import domain.usecase.entity.SpriteSet;

/** It falls to the ground in one piece, lies there for a while, blinks and disappears. */
public class LyingDeath implements DeathStyle {

    private static final int LYING_FRAMES = 70;

    private final Sprite fallen;

    /** @param fallen how it looks on the ground, not null */
    public LyingDeath(Sprite fallen) {
        this.fallen = Objects.requireNonNull(fallen, "fallen");
    }

    @Override
    public boolean advance(Monster dying, int frame) {
        if (frame == 1) {
            dying.lookLike(SpriteSet.same(fallen, fallen));
        }
        return frame > LYING_FRAMES + BlinkDeath.FRAMES;
    }

    @Override
    public boolean hides(int frame) {
        return frame > LYING_FRAMES && BlinkDeath.isOff(frame - LYING_FRAMES);
    }
}
