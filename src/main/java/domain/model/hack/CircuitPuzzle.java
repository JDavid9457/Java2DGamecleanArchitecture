package domain.model.hack;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.random.RandomGenerator;

import domain.model.geometry.Direction;
import domain.model.validation.Preconditions;

/**
 * Circuit rotation hack: a 3x3 grid of rotatable wire tiles between Power In
 * (left side of the middle row) and the Core (right side of the middle row).
 * Every generated board is guaranteed solvable; rotating pieces within the
 * move limit completes the circuit.
 */
public class CircuitPuzzle {

    /** Width and height of the grid. */
    public static final int SIZE = 3;
    /** Row where Power In enters on the left and the Core exits on the right. */
    public static final int PORT_ROW = 1;

    /** Shape of a wire piece before rotation. */
    public enum Piece {
        STRAIGHT(EnumSet.of(Direction.LEFT, Direction.RIGHT)),
        CORNER(EnumSet.of(Direction.UP, Direction.RIGHT)),
        TEE(EnumSet.of(Direction.LEFT, Direction.RIGHT, Direction.DOWN));

        private final Set<Direction> basePorts;

        Piece(Set<Direction> basePorts) {
            this.basePorts = basePorts;
        }

        boolean hasPort(Direction way, int turns) {
            Direction original = way;
            for (int i = 0; i < Math.floorMod(turns, 4); i++) {
                original = rotateCounterClockwise(original);
            }
            return basePorts.contains(original);
        }
    }

    // Each one has a way from Power In to the Core: straight, over the top row and over the bottom one
    private static final List<List<List<Piece>>> LAYOUTS = List.of(
            List.of(List.of(Piece.CORNER, Piece.CORNER, Piece.CORNER),
                    List.of(Piece.STRAIGHT, Piece.STRAIGHT, Piece.STRAIGHT),
                    List.of(Piece.CORNER, Piece.CORNER, Piece.CORNER)),
            List.of(List.of(Piece.CORNER, Piece.STRAIGHT, Piece.CORNER),
                    List.of(Piece.CORNER, Piece.TEE, Piece.CORNER),
                    List.of(Piece.CORNER, Piece.CORNER, Piece.CORNER)),
            List.of(List.of(Piece.CORNER, Piece.CORNER, Piece.CORNER),
                    List.of(Piece.STRAIGHT, Piece.CORNER, Piece.CORNER),
                    List.of(Piece.TEE, Piece.CORNER, Piece.CORNER)));

    private final Piece[][] pieces = new Piece[SIZE][SIZE];
    private final int[][] turns = new int[SIZE][SIZE];
    private final boolean[][] powered = new boolean[SIZE][SIZE];
    private int movesLeft;
    private boolean solved;

    /**
     * Builds a random solvable 3x3 circuit puzzle, scrambled so it is not already solved.
     *
     * @param maxMoves maximum rotations allowed, &gt;= 1
     * @param random   scrambles the pieces, not null
     */
    public CircuitPuzzle(int maxMoves, RandomGenerator random) {
        this.movesLeft = Preconditions.requirePositive(maxMoves, "maxMoves");
        Objects.requireNonNull(random, "random");
        buildSolvableLayout(random);
        scramble(random);
        recomputePower();
    }

    private void buildSolvableLayout(RandomGenerator random) {
        List<List<Piece>> layout = LAYOUTS.get(random.nextInt(LAYOUTS.size()));
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                pieces[col][row] = layout.get(row).get(col);
            }
        }
    }

    private void scramble(RandomGenerator random) {
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                turns[col][row] = random.nextInt(4);
            }
        }
        // Guarantee the player has at least one rotation to make
        recomputePower();
        if (solved) {
            turns[0][PORT_ROW] = (turns[0][PORT_ROW] + 1) % 4;
            solved = false;
        }
    }

    /**
     * Rotates the tile 90 degrees clockwise and updates live power flow.
     *
     * @param col 0..SIZE-1
     * @param row 0..SIZE-1
     * @return status after the rotation
     */
    public PuzzleStatus rotate(int col, int row) {
        if (status() != PuzzleStatus.RUNNING) {
            return status();
        }
        checkBounds(col, row);
        turns[col][row] = (turns[col][row] + 1) % 4;
        movesLeft--;
        recomputePower();
        return status();
    }

    /** @return current progress status */
    public PuzzleStatus status() {
        if (solved) {
            return PuzzleStatus.SOLVED;
        }
        return movesLeft <= 0 ? PuzzleStatus.FAILED : PuzzleStatus.RUNNING;
    }

    /** @return remaining rotations before overheating */
    public int movesLeft() {
        return Math.max(0, movesLeft);
    }

    /** @return true if that tile currently receives power from Power In */
    public boolean isPowered(int col, int row) {
        checkBounds(col, row);
        return powered[col][row];
    }

    /** @return true if that tile currently has an open wire port on that side */
    public boolean hasPort(int col, int row, Direction way) {
        checkBounds(col, row);
        return pieces[col][row].hasPort(Objects.requireNonNull(way, "way"), turns[col][row]);
    }

    /** @return the piece shape at that grid coordinate */
    public Piece pieceAt(int col, int row) {
        checkBounds(col, row);
        return pieces[col][row];
    }

    private void recomputePower() {
        for (boolean[] column : powered) {
            Arrays.fill(column, false);
        }
        Deque<int[]> queue = new ArrayDeque<>();
        if (hasPort(0, PORT_ROW, Direction.LEFT)) {
            powered[0][PORT_ROW] = true;
            queue.add(new int[] { 0, PORT_ROW });
        }
        while (!queue.isEmpty()) {
            spread(queue.poll(), queue);
        }
        solved = powered[SIZE - 1][PORT_ROW] && hasPort(SIZE - 1, PORT_ROW, Direction.RIGHT);
    }

    // The current goes on to the neighbours whose wire meets this one
    private void spread(int[] from, Deque<int[]> queue) {
        for (Direction way : Direction.values()) {
            int col = from[0] + way.dx();
            int row = from[1] + way.dy();
            if (hasPort(from[0], from[1], way) && isInside(col, row) && !powered[col][row]
                    && hasPort(col, row, way.opposite())) {
                powered[col][row] = true;
                queue.add(new int[] { col, row });
            }
        }
    }

    private static boolean isInside(int col, int row) {
        return col >= 0 && col < SIZE && row >= 0 && row < SIZE;
    }

    private static Direction rotateCounterClockwise(Direction way) {
        return switch (way) {
            case UP -> Direction.LEFT;
            case LEFT -> Direction.DOWN;
            case DOWN -> Direction.RIGHT;
            case RIGHT -> Direction.UP;
        };
    }

    private static void checkBounds(int col, int row) {
        if (!isInside(col, row)) {
            throw new IndexOutOfBoundsException("Circuit cell out of range: " + col + "," + row);
        }
    }
}
