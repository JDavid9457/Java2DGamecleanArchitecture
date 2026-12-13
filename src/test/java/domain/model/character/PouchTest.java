package domain.model.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.model.game.Ammo;
import org.junit.jupiter.api.Test;

class PouchTest {

    private final Pouch pouch = new Pouch();

    @Test
    void eachKindCountsOnItsOwnUpToItsMaximum() {
        pouch.add(Ammo.BOTTLE, 15);
        pouch.add(Ammo.BOTTLE, 15);
        pouch.add(Ammo.BULLET, 7);

        assertEquals(Ammo.BOTTLE.max(), pouch.count(Ammo.BOTTLE));
        assertEquals(7, pouch.count(Ammo.BULLET));
        assertEquals(0, pouch.count(Ammo.STONE));
    }

    @Test
    void usingTakesThemOut() {
        pouch.add(Ammo.BULLET, 7);
        pouch.use(Ammo.BULLET, 2);

        assertEquals(5, pouch.count(Ammo.BULLET));
    }

    @Test
    void clearEmptiesIt() {
        pouch.add(Ammo.STONE, 3);
        pouch.clear();

        assertEquals(0, pouch.count(Ammo.STONE));
    }

    @Test
    void contractRejectsBadAmounts() {
        assertThrows(IllegalArgumentException.class, () -> pouch.add(Ammo.STONE, -1));
        assertThrows(IllegalArgumentException.class, () -> pouch.use(Ammo.STONE, 1));
        assertThrows(NullPointerException.class, () -> pouch.count(null));
    }
}
