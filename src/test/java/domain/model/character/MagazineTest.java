package domain.model.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import domain.model.game.Ammo;

class MagazineTest {

    private final Pouch pouch = new Pouch();
    private final Magazine magazine = new Magazine();

    @Test
    void withoutSpecialRoundsNothingIsChosen() {
        pouch.add(Ammo.BULLET, 10);

        magazine.next(pouch);

        assertEquals(Optional.empty(), magazine.special(pouch));
    }

    @Test
    void skipsTheKindsThereAreNoneOf() {
        pouch.add(Ammo.SHOCK, 1);

        magazine.next(pouch);

        assertEquals(Optional.of(Ammo.SHOCK), magazine.special(pouch));
    }

    @Test
    void whatRunsOutIsNoLongerLoaded() {
        pouch.add(Ammo.EXPLOSIVE, 1);
        magazine.next(pouch);

        pouch.use(Ammo.EXPLOSIVE, 1);

        assertEquals(Optional.empty(), magazine.special(pouch));
    }

    @Test
    void contractRejectsNulls() {
        assertThrows(NullPointerException.class, () -> magazine.next(null));
    }
}
