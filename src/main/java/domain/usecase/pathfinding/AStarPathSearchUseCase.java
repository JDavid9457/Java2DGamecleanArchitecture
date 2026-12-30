package domain.usecase.pathfinding;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;

import domain.model.pathfinding.GridPoint;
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
    public List<GridPoint> findPath(boolean[][] solid, GridPoint start, GridPoint goal) {
        Objects.requireNonNull(solid, "solid");
        requireInside(solid, Objects.requireNonNull(start, "start"));
        requireInside(solid, Objects.requireNonNull(goal, "goal"));
        return new Search(solid, start, goal).run(maxSteps);
    }

    private static void requireInside(boolean[][] solid, GridPoint point) {
        if (point.col() >= solid.length || point.row() >= solid[0].length) {
            throw new IllegalArgumentException(point + " is outside the " + solid.length + "x" + solid[0].length
                    + " grid");
        }
    }

    /** State of one search. */
    private static final class Search {
        private final boolean[][] solid;
        private final GridPoint start;
        private final GridPoint goal;
        private final Cell[][] cells;
        private final List<Cell> open = new ArrayList<>();
        private Cell current;

        Search(boolean[][] solid, GridPoint start, GridPoint goal) {
            this.solid = solid;
            this.start = start;
            this.goal = goal;
            this.cells = new Cell[solid.length][solid[0].length];
            current = cellAt(start.col(), start.row());
        }

        List<GridPoint> run(int maxSteps) {
            for (int step = 0; step < maxSteps; step++) {
                current.checked = true;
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
            if (col < 0 || row < 0 || col >= cells.length || row >= cells[0].length || solid[col][row]) {
                return;
            }
            Cell cell = cellAt(col, row);
            if (!cell.open && !cell.checked) {
                cell.open = true;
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

        private Cell cellAt(int col, int row) {
            if (cells[col][row] == null) {
                GridPoint point = new GridPoint(col, row);
                cells[col][row] = new Cell(point, point.manhattanDistance(start), point.manhattanDistance(goal));
            }
            return cells[col][row];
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
        boolean open;
        boolean checked;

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
