package domain.model.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import domain.model.geometry.Direction;

class TruckStateTest {

    private final TruckState truck = new TruckState();

    @Test
    void itRunsOnceItHasEveryPart() {
        truck.fit(CarPart.WHEEL);
        truck.fit(CarPart.ENGINE);
        truck.fit(CarPart.FUEL);
        assertFalse(truck.isFixed());

        assertTrue(truck.fit(CarPart.WHEEL));

        assertTrue(truck.isFixed());
    }

    @Test
    void itTakesNoMorePartsThanItNeeds() {
        assertTrue(truck.fit(CarPart.ENGINE));

        assertFalse(truck.fit(CarPart.ENGINE));

        assertEquals(1, truck.fitted(CarPart.ENGINE));
    }

    @Test
    void aNewGameLeavesItAsItWas() {
        truck.fit(CarPart.FUEL);
        truck.park(new TruckState.Parking(5, 6, Direction.LEFT));

        truck.clear();

        assertEquals(1, truck.missing(CarPart.FUEL));
        assertTrue(truck.parking().isEmpty());
    }
}
