package domain.model.hack;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import domain.model.geometry.Direction;
import domain.model.validation.Preconditions;

/**
 * The code that has to be repeated to get into a machine: a row of arrows, in
 * order, before the time is up. One wrong arrow and it is lost.
 */
public class HackPuzzle {

    /** How it is going. */
    public enum Status { RUNNING, SOLVED, FAILED }

    private final List<Direction> code;
    private final int totalFrames;
    private int framesLeft;
    private int entered;
    private Status status = Status.RUNNING;

    /**
     * @param code   the arrows to repeat, at least one
     * @param frames how long there is, &gt;= 1 (60 a second)
     * @throws IllegalArgumentException if code is empty or frames is less than 1
     */
    public HackPuzzle(List<Direction> code, int frames) {
        this.code = List.copyOf(code);
        Preconditions.requirePositive(this.code.size(), "code length");
        this.totalFrames = Preconditions.requirePositive(frames, "frames");
        this.framesLeft = frames;
    }

    /**
     * @param length how many arrows, &gt;= 1
     * @param frames how long there is, &gt;= 1
     * @param random where the arrows come from, not null
     * @return a puzzle with any arrows
     */
    public static HackPuzzle random(int length, int frames, RandomGenerator random) {
        Direction[] all = Direction.values();
        return new HackPuzzle(Stream.generate(() -> all[random.nextInt(all.length)]).limit(length).toList(), frames);
    }

    /**
     * The next arrow is entered. Nothing happens if it is already over.
     *
     * @param arrow not null
     * @return how it is going after it
     */
    public Status enter(Direction arrow) {
        Objects.requireNonNull(arrow, "arrow");
        if (status == Status.RUNNING) {
            if (arrow != code.get(entered)) {
                status = Status.FAILED;
            } else if (++entered == code.size()) {
                status = Status.SOLVED;
            }
        }
        return status;
    }

    /**
     * One frame passes.
     *
     * @return how it is going: failed when the time is up
     */
    public Status tick() {
        if (status == Status.RUNNING && --framesLeft == 0) {
            status = Status.FAILED;
        }
        return status;
    }

    /** @return how it is going */
    public Status status() {
        return status;
    }

    /** @return the arrows to repeat, in order */
    public List<Direction> code() {
        return code;
    }

    /** @return how many arrows are already right */
    public int entered() {
        return entered;
    }

    /** @return the part of the time that is left, from 1 (all of it) to 0 */
    public double timeLeft() {
        return (double) framesLeft / totalFrames;
    }
}
