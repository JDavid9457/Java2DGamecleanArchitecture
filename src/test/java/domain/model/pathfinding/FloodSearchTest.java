package domain.model.pathfinding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class FloodSearchTest {

    // A wall in column 3 with a hole at the bottom (row 9)
    private static boolean[][] wall() {
        boolean[][] blocked = new boolean[10][10];
        for (int row = 0; row < 9; row++) {
            blocked[3][row] = true;
        }
        return blocked;
    }

    @Test
    void itGoesAroundTheWall() {
        GridPoint goal = new GridPoint(5, 0);

        List<GridPoint> way = new FloodSearch(Ground.of(wall())).wayToNearest(new GridPoint(1, 0), goal::equals);

        assertEquals(goal, way.getLast());
        assertEquals(4 + 18, way.size());
        assertTrue(way.contains(new GridPoint(3, 9)));
    }

    @Test
    void itChoosesTheNearestOne() {
        List<GridPoint> way = new FloodSearch(Ground.of(new boolean[10][10])).wayToNearest(new GridPoint(4, 4),
                place -> place.col() == 9 || place.row() == 2);

        assertEquals(List.of(new GridPoint(4, 3), new GridPoint(4, 2)), way);
    }

    @Test
    void whatCannotBeReachedIsNotFound() {
        boolean[][] blocked = wall();
        blocked[3][9] = true;

        assertTrue(new FloodSearch(Ground.of(blocked)).wayToNearest(new GridPoint(1, 0), new GridPoint(5, 0)::equals).isEmpty());
    }

    @Test
    void alreadyThereThereIsNoWayToGo() {
        GridPoint here = new GridPoint(1, 1);

        assertTrue(new FloodSearch(Ground.of(wall())).wayToNearest(here, here::equals).isEmpty());
    }
}
