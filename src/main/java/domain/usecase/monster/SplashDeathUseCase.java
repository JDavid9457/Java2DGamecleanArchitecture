package domain.usecase.monster;

import java.util.List;

import domain.usecase.monster.gateway.DeathStyle;
import domain.model.entity.ParticleStyle;
import domain.model.game.SoundId;

/** It bursts into drops at once. */
public class SplashDeathUseCase implements DeathStyle {

    private static final int FRAMES = 16;

    private final List<ParticleStyle> drops;

    /**
     * @param drops the kinds of drops that fly out, not null
     * @throws NullPointerException if drops or one of them is null
     */
    public SplashDeathUseCase(List<ParticleStyle> drops) {
        this.drops = List.copyOf(drops);
    }

    @Override
    public boolean advance(MonsterUseCase dying, int frame) {
        if (frame == 1) {
            dying.surroundings().events().playSound(SoundId.SPLASH);
            drops.forEach(dying::burst);
        }
        return frame >= FRAMES;
    }

    // Nothing is left of it from the first moment: only its drops are seen
    @Override
    public boolean hides(int frame) {
        return true;
    }
}
