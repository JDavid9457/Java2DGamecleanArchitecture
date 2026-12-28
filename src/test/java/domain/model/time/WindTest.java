package domain.model.time;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** The wind comes in gusts, to the left like the rain. */
class WindTest {

    @Test
    void withoutWindNothingBends() {
        assertEquals(0f, new Wind(0f, 50).leanAt(3, 4));
    }

    @Test
    void itBendsToTheLeftAndNeverMoreThanItsStrength() {
        double sum = 0;
        for (int moment = 0; moment < 2000; moment++) {
            float lean = new Wind(0.8f, moment).leanAt(7, 9);
            assertTrue(Math.abs(lean) <= 0.8f, "too much at " + moment);
            sum += lean;
        }
        assertTrue(sum < 0);
    }

    @Test
    void treesFarFromEachOtherDoNotMoveAtOnce() {
        Wind wind = new Wind(1f, 100);

        assertNotEquals(wind.leanAt(0, 0), wind.leanAt(6, 0));
    }

    @Test
    void wrongValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Wind(1.5f, 0));
        assertThrows(IllegalArgumentException.class, () -> new Wind(1f, -1));
    }

    @Test
    void theAfternoonIsWindyAndTheSmallHoursAreStill() {
        assertTrue(Wind.usualAt(TimeOfDay.of(15, 0)) > 0.6f);
        assertTrue(Wind.usualAt(TimeOfDay.of(20, 0)) > Wind.usualAt(TimeOfDay.of(18, 0)));
        assertEquals(0f, Wind.usualAt(TimeOfDay.of(4, 0)));
        assertTrue(Wind.usualAt(TimeOfDay.of(23, 59)) < 0.01f);
    }

    @Test
    void onADryAfternoonItBlowsNowAndThen() {
        long windy = IntStream.range(0, 60 * 60)
                .filter(moment -> Wind.onADryDay(TimeOfDay.of(15, 0), moment).strength() > 0f).count();

        assertTrue(windy > 60 * 60 / 5 && windy < 60 * 60 * 4 / 5, "frames of wind in a minute: " + windy);
    }
}
