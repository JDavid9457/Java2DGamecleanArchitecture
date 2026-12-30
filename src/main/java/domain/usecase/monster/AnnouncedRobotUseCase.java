package domain.usecase.monster;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.entity.ParticleStyle;
import domain.model.game.SoundId;
import domain.model.geometry.Direction;
import domain.model.text.GameText;

/**
 * A robot whose attack is seen coming: it plants itself, beeps and gives off
 * sparks for a while, the way it is aiming, so there is time to step aside.
 * Then it attacks, and afterwards it needs a rest. Knocked out, or with a
 * phone in it, it forgets the attack it was preparing.
 */
public abstract class AnnouncedRobotUseCase extends RobotUseCase {

    /**
     * The times of its attack, in frames.
     *
     * @param warning from the beep to the attack, &gt;= 1
     * @param attack  how long the attack lasts, &gt;= 1
     * @param rest    before the next one, &gt;= 0
     */
    protected record Drill(int warning, int attack, int rest) {
    }

    private static final int SPARKS_EVERY = 12;
    private static final ParticleStyle WARNING = new ParticleStyle(0xFF5A3C, 5, 1, 14);

    private final Drill drill;
    private final GameText warning;
    // Frames since the beep; -1 while it is not attacking
    private int frame = -1;
    private Direction aim = Direction.DOWN;
    private int resting;

    /**
     * @param game    the place, not null
     * @param kind    its model, not null
     * @param drill   the times of its attack, not null
     * @param warning what it says before, not null
     */
    protected AnnouncedRobotUseCase(Surroundings game, RobotKindUseCase kind, Drill drill, GameText warning) {
        super(game, kind);
        this.drill = drill;
        this.warning = warning;
    }

    /**
     * One frame of the attack itself, the way it was aiming.
     *
     * @param sinceItBegan 0 in the first one
     */
    protected abstract void attack(int sinceItBegan);

    /** @return true from the warning to the end of the attack */
    public final boolean isFiring() {
        return frame >= 0;
    }

    @Override
    public final boolean canShoot() {
        return !isFiring() && resting == 0;
    }

    /** It only gives the warning: the attack comes later, the way it faces now. */
    @Override
    public final boolean shoot() {
        if (!canShoot()) {
            return false;
        }
        frame = 0;
        aim = direction();
        events().playSound(SoundId.BEEP);
        speech().say(warning.text());
        return true;
    }

    @Override
    public void setAction() {
        resting = Math.max(0, resting - 1);
        if (isFiring()) {
            face(aim);
            goOnAttacking();
        } else {
            super.setAction();
        }
    }

    private void goOnAttacking() {
        frame++;
        int sinceItBegan = frame - drill.warning();
        if (sinceItBegan < 0) {
            holdStill();
            if (frame % SPARKS_EVERY == 0) {
                burst(WARNING);
            }
            return;
        }
        attack(sinceItBegan);
        if (sinceItBegan >= drill.attack() - 1) {
            ceaseFire();
        }
    }

    /** The attack is over, or it is called off: now it rests. */
    protected void ceaseFire() {
        if (isFiring()) {
            frame = -1;
            resting = drill.rest();
        }
    }

    @Override
    public void stun(int frames) {
        ceaseFire();
        super.stun(frames);
    }

    @Override
    public void connect() {
        ceaseFire();
        super.connect();
    }
}
