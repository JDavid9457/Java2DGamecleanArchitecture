package domain.usecase.monster;

import java.util.Objects;
import java.util.random.RandomGenerator;

import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.SeveredPart;
import domain.usecase.entity.SpriteSet;

/**
 * It falls to the ground and its gun flies out of its hands; now and then its
 * finger is still on the trigger and a last burst goes up in the air (it hurts
 * nobody). It lies there for a while, blinks and disappears.
 */
public class FallingDeath implements DeathStyle {

    private static final int LYING_FRAMES = 70;
    private static final int LAST_BURST_ONE_IN = 3;
    private static final int LAST_SHOTS = 3;
    private static final int SHOT_FRAMES = 8;
    private static final ParticleStyle FLASHES = new ParticleStyle(0xFFD25A, 4, 3, 10);

    private final Sprite fallen;
    private final Sprite gun;
    private final RandomGenerator random;
    private boolean lastBurst;

    /**
     * @param fallen how it looks on the ground, not null
     * @param gun    the gun that flies off, not null
     * @param random decides whether there is a last burst, not null
     */
    public FallingDeath(Sprite fallen, Sprite gun, RandomGenerator random) {
        this.fallen = Objects.requireNonNull(fallen, "fallen");
        this.gun = Objects.requireNonNull(gun, "gun");
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public boolean advance(Monster dying, int frame) {
        if (frame == 1) {
            fall(dying);
        }
        if (lastBurst && frame % SHOT_FRAMES == 0 && frame <= LAST_SHOTS * SHOT_FRAMES) {
            dying.surroundings().events().playSound(SoundId.GUNSHOT);
            dying.burst(FLASHES);
        }
        return frame > LYING_FRAMES + BlinkDeath.FRAMES;
    }

    private void fall(Monster dying) {
        lastBurst = random.nextInt(LAST_BURST_ONE_IN) == 0;
        dying.lowerWeapon();
        dying.lookLike(SpriteSet.same(fallen, fallen));
        dying.surroundings().world().particles
                .add(new SeveredPart(dying.surroundings(), dying, gun, dying.direction().opposite()));
    }

    @Override
    public boolean hides(int frame) {
        return frame > LYING_FRAMES && BlinkDeath.isOff(frame - LYING_FRAMES);
    }
}
