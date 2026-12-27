package domain.model.hack;

import java.util.List;
import java.util.random.RandomGenerator;

import domain.model.validation.Preconditions;

/**
 * The signal that has to be lined up to get into a machine: a few lines, each
 * with a loose piece that slides from side to side. They are fixed one by one,
 * by stopping the piece when it is in the middle; each line is faster than the
 * one before. Too many mistakes and it is lost.
 */
public class SignalPuzzle {

    /** How it is going. */
    public enum Status { RUNNING, SOLVED, FAILED }

    /** How far from the middle a piece still counts as lined up (the ends are at -1 and 1). */
    public static final double TOLERANCE = 0.12;

    private final List<Integer> periods;
    private final int[] offsets;
    private int mistakesLeft;
    private int frames;
    private int aligned;

    /**
     * @param periods      frames each piece takes to go and come back, one for each line, at least one, all &gt;= 2
     * @param mistakesLeft how many are forgiven, &gt;= 0; one more and it is lost
     * @param random       where each piece starts, not null
     * @throws IllegalArgumentException if there are no lines or a number is out of range
     */
    public SignalPuzzle(List<Integer> periods, int mistakesLeft, RandomGenerator random) {
        this.periods = List.copyOf(periods);
        Preconditions.requirePositive(this.periods.size(), "lines");
        this.periods.forEach(period -> Preconditions.requirePositive(period - 1, "period - 1"));
        this.mistakesLeft = Preconditions.requireNonNegative(mistakesLeft, "mistakesLeft");
        this.offsets = this.periods.stream().mapToInt(random::nextInt).toArray();
    }

    /** One frame passes: the loose pieces move. */
    public void tick() {
        frames++;
    }

    /**
     * The player stops the piece of the current line where it is now. In the
     * middle, the line is fixed; anywhere else it is a mistake and the piece
     * goes on. Nothing happens if it is already over.
     *
     * @return how it is going after it
     */
    public Status stop() {
        if (status() == Status.RUNNING) {
            if (isCentered(aligned)) {
                aligned++;
            } else {
                mistakesLeft--;
            }
        }
        return status();
    }

    /** @return how it is going */
    public Status status() {
        if (mistakesLeft < 0) {
            return Status.FAILED;
        }
        return aligned == periods.size() ? Status.SOLVED : Status.RUNNING;
    }

    /** @return how many lines there are */
    public int lines() {
        return periods.size();
    }

    /** @return how many lines are already fixed; the next one is the current one */
    public int aligned() {
        return aligned;
    }

    /** @return how many mistakes are still forgiven, 0 to what it was given */
    public int mistakesLeft() {
        return Math.max(0, mistakesLeft);
    }

    /**
     * @param line 0 to lines() - 1
     * @return where its piece is, from -1 (left) to 1 (right); 0, the middle, once it is fixed
     */
    public double position(int line) {
        if (line < aligned) {
            return 0;
        }
        int period = periods.get(line);
        double turn = (double) ((frames + offsets[line]) % period) / period;
        return 1 - 4 * Math.abs(turn - 0.5);
    }

    /** @return true if the piece of that line is in the middle now */
    public boolean isCentered(int line) {
        return Math.abs(position(line)) <= TOLERANCE;
    }
}
