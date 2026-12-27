package domain.model.pathfinding;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

/** Looks for the nearest tile of a kind, spreading from a place in every direction like water. */
public class FloodSearch {

    private static final int[][] STEPS = { { 0, -1 }, { 0, 1 }, { -1, 0 }, { 1, 0 } };

    private final boolean[][] blocked;

    /** @param blocked [column][row], true where nobody can walk; not null */
    public FloodSearch(boolean[][] blocked) {
        this.blocked = Objects.requireNonNull(blocked, "blocked");
    }

    /**
     * @param start where from, not null
     * @param goal  true for the tiles that are looked for, not null
     * @return the tiles to go through, without the first one; empty if there is no such tile that can be reached,
     *         or start is one
     */
    public List<GridPoint> wayToNearest(GridPoint start, Predicate<GridPoint> goal) {
        Map<GridPoint, GridPoint> cameFrom = new HashMap<>();
        Deque<GridPoint> next = new ArrayDeque<>();
        cameFrom.put(start, start);
        next.add(start);
        while (!next.isEmpty()) {
            GridPoint here = next.poll();
            if (goal.test(here)) {
                return wayTo(here, cameFrom);
            }
            for (int[] step : STEPS) {
                int col = here.col() + step[0];
                int row = here.row() + step[1];
                if (isFree(col, row) && cameFrom.putIfAbsent(new GridPoint(col, row), here) == null) {
                    next.add(new GridPoint(col, row));
                }
            }
        }
        return List.of();
    }

    private boolean isFree(int col, int row) {
        return col >= 0 && row >= 0 && col < blocked.length && row < blocked[0].length && !blocked[col][row];
    }

    private static List<GridPoint> wayTo(GridPoint goal, Map<GridPoint, GridPoint> cameFrom) {
        LinkedList<GridPoint> way = new LinkedList<>();
        GridPoint place = goal;
        while (!cameFrom.get(place).equals(place)) {
            way.addFirst(place);
            place = cameFrom.get(place);
        }
        return List.copyOf(way);
    }
}
