package domain.model.character;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class IntoxicationTest {

    private final Intoxication state = new Intoxication();

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            state.tick();
        }
    }

    @Test
    void eachDrinkMakesThemDrunker() {
        assertFalse(state.drink());
        double one = state.drunkenness();
        assertFalse(state.drink());

        assertTrue(state.drunkenness() > one);
    }

    @Test
    void oneTooManyAndTheyThrowUp() {
        for (int i = 1; i < Intoxication.DRINKS_TO_VOMIT; i++) {
            assertFalse(state.drink());
        }

        assertTrue(state.drink());
        assertTrue(state.isSick());
        frames(Intoxication.SICK_FRAMES);
        assertFalse(state.isSick());
    }

    @Test
    void theDrinksWearOffOneAtATime() {
        state.drink();
        state.drink();

        frames(Intoxication.DRINK_FRAMES);
        assertTrue(state.drunkenness() > 0);
        frames(Intoxication.DRINK_FRAMES);
        assertEquals(0, state.drunkenness());
    }

    @Test
    void theVisionsComeAndGoLittleByLittle() {
        state.hallucinate(800);
        assertEquals(0, state.visions());

        frames(400);
        assertEquals(1, state.visions());
        frames(300);
        assertTrue(state.visions() > 0 && state.visions() < 1);
        frames(100);
        assertEquals(0, state.visions());
    }

    @Test
    void clearLeavesThemSober() {
        state.drink();
        state.hallucinate(100);
        state.smoke(100);

        state.clear();

        assertEquals(0, state.drunkenness());
        assertEquals(0, state.visionsLeft());
        assertFalse(state.isSmoking());
    }
}
