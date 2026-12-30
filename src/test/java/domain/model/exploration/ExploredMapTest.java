package domain.model.exploration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.pathfinding.GridPoint;

class ExploredMapTest {

    private final ExploredMap explored = new ExploredMap();

    @Test
    void aCircleAroundThePlaceIsSeen() {
        explored.reveal(0, new GridPoint(20, 30), 5);

        assertTrue(explored.isExplored(0, 20, 30));
        assertTrue(explored.isExplored(0, 25, 30));
        assertTrue(explored.isExplored(0, 20, 25));
        assertFalse(explored.isExplored(0, 26, 30));
        assertFalse(explored.isExplored(0, 24, 34));
        assertFalse(explored.isExplored(1, 20, 30));
    }

    @Test
    void onTheEdgeOfTheMapItDoesNotSpillOver() {
        explored.reveal(0, new GridPoint(1, 0), 3);
        explored.reveal(0, new GridPoint(ExploredMap.MAX_SIDE - 1, 50), 3);

        assertTrue(explored.isExplored(0, 0, 0));
        assertFalse(explored.isExplored(0, -1, 0));
        assertFalse(explored.isExplored(0, 0, 51));
        assertFalse(explored.isExplored(0, ExploredMap.MAX_SIDE, 50));
    }

    @Test
    void itCanBeSavedAndRestored() {
        explored.reveal(2, new GridPoint(20, 30), 5);
        ExploredMap other = new ExploredMap();

        other.restore(2, explored.toBytes(2));

        assertTrue(other.isExplored(2, 23, 31));
        assertFalse(other.isExplored(2, 40, 31));
    }

    @Test
    void aNewGameHasSeenNothing() {
        explored.reveal(0, new GridPoint(20, 30), 5);

        explored.clear();

        assertFalse(explored.isExplored(0, 20, 30));
    }

    @Test
    void countsOnlySeenTilesInsideTheMap() {
        assertEquals(0, explored.exploredCount(0, 10, 10));

        explored.reveal(0, new GridPoint(0, 0), 1);

        assertEquals(3, explored.exploredCount(0, 10, 10));
        assertEquals(1, explored.exploredCount(0, 1, 1));
        assertEquals(0, explored.exploredCount(1, 10, 10));
        assertEquals(0, explored.exploredCount(0, 0, 10));
    }
}
