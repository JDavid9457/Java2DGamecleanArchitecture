package domain.usecase.pathfinding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import domain.model.pathfinding.GridPoint;
import domain.model.pathfinding.Ground;
import domain.model.pathfinding.gateway.PathSearch;

class AStarPathSearchUseCaseTest {

    private final PathSearch search = new AStarPathSearchUseCase(500);

    /** Builds a grid from rows of text: '#' is solid, anything else is free. */
    private static boolean[][] grid(String... rows) {
        boolean[][] solid = new boolean[rows[0].length()][rows.length];
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < rows[row].length(); col++) {
                solid[col][row] = rows[row].charAt(col) == '#';
            }
        }
        return solid;
    }

    private static GridPoint p(int col, int row) {
        return new GridPoint(col, row);
    }

    @Test
    void straightLineWhenNothingIsInTheWay() {
        List<GridPoint> path = search.findPath(Ground.of(grid(".....")), p(0, 0), p(4, 0));

        assertEquals(List.of(p(1, 0), p(2, 0), p(3, 0), p(4, 0)), path);
    }

    @Test
    void goesAroundAWall() {
        boolean[][] solid = grid(
                ".#.",
                ".#.",
                "...");

        List<GridPoint> path = search.findPath(Ground.of(solid), p(0, 0), p(2, 0));

        assertEquals(6, path.size());
        assertEquals(p(2, 0), path.get(path.size() - 1));
        assertTrue(path.stream().noneMatch(point -> solid[point.col()][point.row()]));
    }

    @Test
    void everyStepIsNextToThePreviousOne() {
        List<GridPoint> path = search.findPath(Ground.of(grid(
                "....#....",
                ".##.#.##.",
                ".#..#..#.",
                ".#.###.#.",
                ".........")), p(0, 0), p(8, 0));

        GridPoint previous = p(0, 0);
        for (GridPoint point : path) {
            assertEquals(1, previous.manhattanDistance(point));
            previous = point;
        }
    }

    @Test
    void emptyWhenTheGoalCannotBeReached() {
        assertTrue(search.findPath(Ground.of(grid(".#.")), p(0, 0), p(2, 0)).isEmpty());
    }

    @Test
    void emptyWhenTheSearchTakesTooManySteps() {
        PathSearch impatient = new AStarPathSearchUseCase(2);
        assertTrue(impatient.findPath(Ground.of(grid("......")), p(0, 0), p(5, 0)).isEmpty());
    }

    @Test
    void contractRejectsInvalidArguments() {
        boolean[][] solid = grid("...");
        assertThrows(NullPointerException.class, () -> search.findPath(null, p(0, 0), p(1, 0)));
        assertThrows(NullPointerException.class, () -> search.findPath(Ground.of(solid), null, p(1, 0)));
        assertThrows(IllegalArgumentException.class, () -> search.findPath(Ground.of(solid), p(0, 0), p(3, 0)));
        assertThrows(IllegalArgumentException.class, () -> new AStarPathSearchUseCase(0));
        assertThrows(IllegalArgumentException.class, () -> p(-1, 0));
    }

    @Test
    void resultCannotBeModified() {
        List<GridPoint> path = search.findPath(Ground.of(grid("..")), p(0, 0), p(1, 0));
        assertFalse(path.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> path.add(p(0, 0)));
    }
}
