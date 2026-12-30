package domain.usecase.monster;

import java.util.List;
import java.util.Objects;

import domain.usecase.monster.gateway.DeathStyle;
import domain.model.entity.ParticleStyle;
import domain.model.game.SoundId;
import domain.model.text.GameText;
import domain.model.validation.Preconditions;
import domain.usecase.entity.ExplosionUseCase;
import domain.usecase.entity.SpriteSetUseCase;

/**
 * It beeps faster and faster, giving off sparks, and blows up hurting whoever
 * is near: there is time to run, or to lure other monsters to it.
 */
public class ExplodingDeathUseCase implements DeathStyle {

    /** Frames from the first beep to the explosion. */
    public static final int FUSE_FRAMES = 72;

    private static final List<Integer> BEEPS = List.of(1, 20, 35, 46, 54, 60, 66);
    // After each beep it stays lit this many frames
    private static final int LIT_FRAMES = 5;
    private static final ParticleStyle SPARKS = new ParticleStyle(0xFFE27A, 5, 2, 18);

    private final SpriteSetUseCase normal;
    private final SpriteSetUseCase lit;
    private final int alreadyBurnt;

    /**
     * @param normal how it looks between beeps, not null
     * @param lit    how it looks at each beep, not null
     * @param fuse   frames until it blows up, 1 to {@link #FUSE_FRAMES}
     */
    public ExplodingDeathUseCase(SpriteSetUseCase normal, SpriteSetUseCase lit, int fuse) {
        this.normal = Objects.requireNonNull(normal, "normal");
        this.lit = Objects.requireNonNull(lit, "lit");
        this.alreadyBurnt = Preconditions.requireNonNegative(FUSE_FRAMES - fuse, "FUSE_FRAMES - fuse");
    }

    @Override
    public boolean advance(MonsterUseCase dying, int dyingFrame) {
        if (dyingFrame == 1) {
            dying.speech().say(GameText.ROBOT_SELF_DESTRUCT.text());
        }
        int frame = dyingFrame + alreadyBurnt;
        if (BEEPS.contains(frame)) {
            dying.surroundings().events().playSound(SoundId.BEEP);
            dying.lookLike(lit);
            dying.burst(SPARKS);
        } else if (BEEPS.contains(frame - LIT_FRAMES)) {
            dying.lookLike(normal);
        }
        if (frame == FUSE_FRAMES) {
            ExplosionUseCase.at(dying.surroundings(), dying);
        }
        return frame >= FUSE_FRAMES;
    }

    @Override
    public boolean hides(int frame) {
        return frame + alreadyBurnt >= FUSE_FRAMES;
    }
}
