package domain.model.pathfinding.gateway;

import java.util.List;

import domain.model.pathfinding.GridPoint;

/** Contract for finding a way through a grid, moving up, down, left or right. */
public interface PathSearch {

    /**
     * @param solid blocked cells, indexed as [col][row]; not null, at least 1x1, all rows the same length
     * @param start where the search starts, inside the grid, not null
     * @param goal  where it must arrive, inside the grid, not null
     * @return the cells to walk through, in order, without start and ending at goal;
     *         an empty list if there is no path (or it is too long to find); never null
     * @throws NullPointerException     if an argument is null
     * @throws IllegalArgumentException if start or goal is outside the grid
     */
    List<GridPoint> findPath(boolean[][] solid, GridPoint start, GridPoint goal);
}
