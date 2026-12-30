package domain.model.hack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

import domain.model.geometry.Direction;
import domain.model.validation.Preconditions;

/**
 * Command sequence hack: the robot expects a sequence of directional commands
 * entered in exact order. Too many wrong commands trigger the alarm.
 */
public class CommandPuzzle {

    private static final Direction[] DIRECTIONS = Direction.values();

    private final List<Direction> sequence;
    private int mistakesLeft;
    private int entered;
    private boolean lastWasMistake;

    /**
     * @param length       number of commands in the sequence, &gt;= 1
     * @param mistakesLeft mistakes forgiven before failing, &gt;= 0
     * @param random       generates the sequence, not null
     */
    public CommandPuzzle(int length, int mistakesLeft, RandomGenerator random) {
        Preconditions.requirePositive(length, "length");
        Objects.requireNonNull(random, "random");
        List<Direction> built = new ArrayList<>(length);
        for (int i = 0; i < length; i++) {
            built.add(DIRECTIONS[random.nextInt(DIRECTIONS.length)]);
        }
        this.sequence = List.copyOf(built);
        this.mistakesLeft = Preconditions.requireNonNegative(mistakesLeft, "mistakesLeft");
    }

    /**
     * Enters the next command in the sequence.
     *
     * @param command not null
     * @return status after entering the command
     */
    public PuzzleStatus enter(Direction command) {
        Objects.requireNonNull(command, "command");
        if (status() == PuzzleStatus.RUNNING) {
            if (sequence.get(entered) == command) {
                entered++;
                lastWasMistake = false;
            } else {
                mistakesLeft--;
                lastWasMistake = true;
            }
        }
        return status();
    }

    /** @return current progress status */
    public PuzzleStatus status() {
        if (mistakesLeft < 0) {
            return PuzzleStatus.FAILED;
        }
        return entered == sequence.size() ? PuzzleStatus.SOLVED : PuzzleStatus.RUNNING;
    }

    /** @return the full command sequence, unmodifiable */
    public List<Direction> sequence() {
        return sequence;
    }

    /** @return how many commands have been matched so far */
    public int entered() {
        return entered;
    }

    /** @return forgiven mistakes still remaining */
    public int mistakesLeft() {
        return Math.max(0, mistakesLeft);
    }

    /** @return true if the most recent input was wrong */
    public boolean lastWasMistake() {
        return lastWasMistake;
    }
}
