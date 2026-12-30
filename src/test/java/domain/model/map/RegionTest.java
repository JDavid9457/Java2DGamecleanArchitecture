package domain.model.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import domain.model.pathfinding.GridPoint;

class RegionTest {

    @Test
    void everyPlaceIsInItsRegion() {
        assertEquals(Optional.of(Region.TOWN), Region.at(new GridPoint(40, 70)));
        assertEquals(Optional.of(Region.SLIME_WOODS), Region.at(new GridPoint(120, 30)));
        assertEquals(Optional.of(Region.CRASH_CLEARING), Region.at(new GridPoint(57, 29)), "it is inside the woods");
        assertEquals(Optional.empty(), Region.at(new GridPoint(100, 96)));
    }

    @Test
    void theDistanceIsCountedFromItsLimits() {
        assertEquals(0, Region.ARMY_BASE.tilesTo(new GridPoint(90, 90)));
        assertEquals(10, Region.ARMY_BASE.tilesTo(new GridPoint(100, 82)));
        assertTrue(Region.SLIME_WOODS.contains(new GridPoint(105, 8)));
        assertFalse(Region.SLIME_WOODS.contains(new GridPoint(104, 21)));
    }

    @Test
    void theSlimesLiveFarFromTheHouses() {
        for (Region homes : new Region[] { Region.VILLAGE, Region.TOWN, Region.CRASH_CLEARING }) {
            for (int row = 8; row <= 57; row++) {
                assertTrue(homes.tilesTo(new GridPoint(105, row)) > 30, homes.name());
            }
        }
    }
}
