package domain.usecase.monster;

import java.util.Objects;

import domain.usecase.monster.gateway.DeathStyle;
import domain.model.game.Sprite;
import domain.usecase.entity.SpriteSetUseCase;

/** It falls to the ground in one piece, lies there for a while, blinks and disappears. */
public class LyingDeathUseCase implements DeathStyle {

    private static final int LYING_FRAMES = 70;

    private final Sprite fallen;

    /** @param fallen how it looks on the ground, not null */
    public LyingDeathUseCase(Sprite fallen) {
        this.fallen = Objects.requireNonNull(fallen, "fallen");
    }

    @Override
    public boolean advance(MonsterUseCase dying, int frame) {
        if (frame == 1) {
            dying.lookLike(SpriteSetUseCase.same(fallen, fallen));
        }
        return frame > LYING_FRAMES + BlinkDeathUseCase.FRAMES;
    }

    @Override
    public boolean hides(int frame) {
        return frame > LYING_FRAMES && BlinkDeathUseCase.isOff(frame - LYING_FRAMES);
    }
}
