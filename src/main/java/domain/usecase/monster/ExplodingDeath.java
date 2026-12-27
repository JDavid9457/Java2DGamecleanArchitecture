package domain.usecase.monster;

import java.util.List;
import java.util.Objects;

import domain.model.game.SoundId;
import domain.usecase.entity.Explosion;
import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.SpriteSet;
import domain.usecase.text.GameText;

/**
 * It beeps faster and faster, giving off sparks, and blows up hurting whoever
 * is near: there is time to run, or to lure other monsters to it.
 */
public class ExplodingDeath implements DeathStyle {

    /** Frames from the first beep to the explosion. */
    public static final int FUSE_FRAMES = 72;

    private static final List<Integer> BEEPS = List.of(1, 20, 35, 46, 54, 60, 66);
    // After each beep it stays lit this many frames
    private static final int LIT_FRAMES = 5;
    private static final ParticleStyle SPARKS = new ParticleStyle(0xFFE27A, 5, 2, 18);

    private final SpriteSet normal;
    private final SpriteSet lit;

    /**
     * @param normal how it looks between beeps, not null
     * @param lit    how it looks at each beep, not null
     */
    public ExplodingDeath(SpriteSet normal, SpriteSet lit) {
        this.normal = Objects.requireNonNull(normal, "normal");
        this.lit = Objects.requireNonNull(lit, "lit");
    }

    @Override
    public boolean advance(Monster dying, int frame) {
        if (frame == 1) {
            dying.speech().say(GameText.ROBOT_SELF_DESTRUCT);
        }
        if (BEEPS.contains(frame)) {
            dying.surroundings().events().playSound(SoundId.BEEP);
            dying.lookLike(lit);
            dying.burst(SPARKS);
        } else if (BEEPS.contains(frame - LIT_FRAMES)) {
            dying.lookLike(normal);
        }
        if (frame == FUSE_FRAMES) {
            Explosion.at(dying.surroundings(), dying);
        }
        return frame >= FUSE_FRAMES;
    }

    @Override
    public boolean hides(int frame) {
        return frame >= FUSE_FRAMES;
    }
}
