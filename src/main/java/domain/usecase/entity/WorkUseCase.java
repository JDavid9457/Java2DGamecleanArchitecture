package domain.usecase.entity;

import java.util.Objects;

import domain.model.character.TimedEffect;

/** Something the player does with their hands for a while: until it is done they can do nothing else. */
public final class WorkUseCase {

    private final TimedEffect time = new TimedEffect();
    private Runnable done = () -> { };

    /**
     * @param frames how long it takes, &gt;= 1
     * @param done   what happens at the end, not null
     */
    void start(int frames, Runnable done) {
        this.done = Objects.requireNonNull(done, "done");
        time.start(frames);
    }

    void tick() {
        if (time.isActive()) {
            time.tick();
            if (!time.isActive()) {
                done.run();
            }
        }
    }

    void giveUp() {
        time.stop();
    }

    /** True while the player is working. */
    public boolean isActive() {
        return time.isActive();
    }

    /** @return how much is done: 0 just started .. 1 */
    public double progress() {
        return 1 - time.left();
    }
}
