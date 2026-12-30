package domain.model.hack;

import java.util.Objects;
import java.util.random.RandomGenerator;

import domain.model.hack.PulseWave.Dial;
import domain.model.validation.Preconditions;

/**
 * Electronic pulse hack: the player tunes the frequency and the amplitude of
 * their signal until it looks like the target, and locks it. Each signal that
 * is locked brings another target, until all are done, the mistakes are too
 * many or the time is over.
 */
public class PulsePuzzle {

    /** How alike the signals have to be to lock them, in percent. */
    public static final int MATCH_NEEDED = 95;
    private static final PulseWave START = new PulseWave(25, 55);
    private static final int LOWEST_FREQUENCY = 10;
    private static final int LOWEST_AMPLITUDE = 25;
    // A new target is never this close to the signal of the player: there is always something to tune
    private static final int TOO_ALIKE = 85;

    /**
     * How hard it is.
     *
     * @param signals  how many have to be locked, &gt; 0
     * @param mistakes the one that ends it, &gt; 0
     * @param frames   how long there is for all of them, &gt; 0
     */
    public record Rules(int signals, int mistakes, int frames) {
        public Rules {
            Preconditions.requirePositive(signals, "signals");
            Preconditions.requirePositive(mistakes, "mistakes");
            Preconditions.requirePositive(frames, "frames");
        }
    }

    private final Rules rules;
    private final RandomGenerator random;
    private PulseWave yours = START;
    private PulseWave target;
    private int framesLeft;
    private int locked;
    private int mistakes;

    /**
     * @param rules  how hard it is, not null
     * @param random where the targets come from, not null
     */
    public PulsePuzzle(Rules rules, RandomGenerator random) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.random = Objects.requireNonNull(random, "random");
        framesLeft = rules.frames();
        target = newTarget();
    }

    private PulseWave newTarget() {
        PulseWave next;
        do {
            next = new PulseWave(random.nextInt(LOWEST_FREQUENCY, PulseWave.MAX + 1),
                    random.nextInt(LOWEST_AMPLITUDE, PulseWave.MAX + 1));
        } while (yours.match(next) > TOO_ALIKE);
        return next;
    }

    /** One frame less. */
    public void tick() {
        if (status() == PuzzleStatus.RUNNING) {
            framesLeft--;
        }
    }

    /**
     * The player moves a dial of their signal.
     *
     * @param dial  which one, not null
     * @param value where it is left; past an end, it stays at the end
     */
    public void tune(Dial dial, int value) {
        yours = yours.with(Objects.requireNonNull(dial, "dial"), value);
    }

    /**
     * The player says that both signals are the same: if they are alike
     * enough, the next target comes; if not, it is a mistake.
     *
     * @return how it goes on
     */
    public PuzzleStatus lock() {
        if (status() != PuzzleStatus.RUNNING) {
            return status();
        }
        if (!isAlike()) {
            mistakes++;
        } else {
            locked++;
            if (locked < rules.signals()) {
                target = newTarget();
            }
        }
        return status();
    }

    /** @return how it is going */
    public PuzzleStatus status() {
        if (locked == rules.signals()) {
            return PuzzleStatus.SOLVED;
        }
        return mistakes >= rules.mistakes() || framesLeft <= 0 ? PuzzleStatus.FAILED : PuzzleStatus.RUNNING;
    }

    /** @return the signal to copy */
    public PulseWave target() {
        return target;
    }

    /** @return the signal of the player */
    public PulseWave yours() {
        return yours;
    }

    /** @return how alike both signals are, in percent */
    public int match() {
        return yours.match(target);
    }

    /** @return true if locking the signal now would be right */
    public boolean isAlike() {
        return match() >= MATCH_NEEDED;
    }

    /** @return the signals already locked */
    public int locked() {
        return locked;
    }

    /** @return the mistakes made */
    public int mistakes() {
        return mistakes;
    }

    /** @return how hard it is */
    public Rules rules() {
        return rules;
    }

    /** @return how long it has been going on, in frames */
    public int framesUsed() {
        return rules.frames() - framesLeft;
    }

    /** @return the time left, from 1 (all of it) to 0 */
    public double timeLeft() {
        return (double) framesLeft / rules.frames();
    }
}
