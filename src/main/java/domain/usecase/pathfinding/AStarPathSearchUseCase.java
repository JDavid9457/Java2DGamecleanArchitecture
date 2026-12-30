package domain.usecase.pathfinding;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import domain.model.pathfinding.GridPoint;
import domain.model.pathfinding.Ground;
import domain.model.pathfinding.gateway.PathSearch;

/**
 * Best-first search on a grid, as in the original game: each cell costs its
 * distance from the start (g) plus its distance to the goal (h); ties are
 * broken by the lower g. Gives up after a maximum number of steps.
 */
public final class AStarPathSearchUseCase implements PathSearch {

    private final int maxSteps;

    /**
     * @param maxSteps how many cells to explore before giving up, &gt;= 1
     * @throws IllegalArgumentException if maxSteps is less than 1
     */
    public AStarPathSearchUseCase(int maxSteps) {
        if (maxSteps < 1) {
            throw new IllegalArgumentException("maxSteps must be >= 1 but was " + maxSteps);
        }
        this.maxSteps = maxSteps;
    }

    @Override
    public List<GridPoint> findPath(Ground ground, GridPoint start, GridPoint goal) {
        Objects.requireNonNull(ground, "ground");
        requireInside(ground, Objects.requireNonNull(start, "start"));
        requireInside(ground, Objects.requireNonNull(goal, "goal"));
        return new Search(ground, start, goal).run(maxSteps);
    }

    private static void requireInside(Ground ground, GridPoint point) {
        if (!ground.contains(point.col(), point.row())) {
            throw new IllegalArgumentException(point + " is outside the " + ground.columns() + "x" + ground.rows()
                    + " grid");
        }
    }

    /** State of one search. */
    private static final class Search {
        private final Ground ground;
        private final GridPoint start;
        private final GridPoint goal;
        private final Map<GridPoint, Cell> cells = new HashMap<>();
        private final List<Cell> open = new ArrayList<>();
        private Cell current;

        Search(Ground ground, GridPoint start, GridPoint goal) {
            this.ground = ground;
            this.start = start;
            this.goal = goal;
            current = open(start);
        }

        List<GridPoint> run(int maxSteps) {
            for (int step = 0; step < maxSteps; step++) {
                open.remove(current);
                openNeighbours();
                if (open.isEmpty()) {
                    break;
                }
                current = best();
                if (current.point.equals(goal)) {
                    return pathTo(current);
                }
            }
            return List.of();
        }

        private void openNeighbours() {
            int col = current.point.col();
            int row = current.point.row();
            tryOpen(col, row - 1);
            tryOpen(col - 1, row);
            tryOpen(col, row + 1);
            tryOpen(col + 1, row);
        }

        private void tryOpen(int col, int row) {
            if (!ground.contains(col, row)) {
                return;
            }
            GridPoint point = new GridPoint(col, row);
            if (!cells.containsKey(point) && ground.isFree(col, row)) {
                Cell cell = open(point);
                cell.parent = current;
                open.add(cell);
            }
        }

        // Lowest total cost; on a tie, the one closest to the start. First found wins.
        private Cell best() {
            Cell best = open.get(0);
            for (Cell cell : open) {
                if (cell.fCost() < best.fCost() || (cell.fCost() == best.fCost() && cell.gCost < best.gCost)) {
                    best = cell;
                }
            }
            return best;
        }

        // Each one is opened only once: from then on it is waiting or already looked at
        private Cell open(GridPoint point) {
            Cell cell = new Cell(point, point.manhattanDistance(start), point.manhattanDistance(goal));
            cells.put(point, cell);
            return cell;
        }

        private List<GridPoint> pathTo(Cell end) {
            LinkedList<GridPoint> path = new LinkedList<>();
            for (Cell cell = end; !cell.point.equals(start); cell = cell.parent) {
                path.addFirst(cell.point);
            }
            return List.copyOf(path);
        }
    }

    private static final class Cell {
        final GridPoint point;
        final int gCost;
        final int hCost;
        Cell parent;

        Cell(GridPoint point, int gCost, int hCost) {
            this.point = point;
            this.gCost = gCost;
            this.hCost = hCost;
        }

        int fCost() {
            return gCost + hCost;
        }
    }
}
