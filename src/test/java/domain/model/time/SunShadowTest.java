package domain.model.time;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Shadows go round with the sun. */
class SunShadowTest {

    @Test
    void theyFallToTheLeftInTheMorningAndToTheRightInTheEvening() {
        assertTrue(SunShadow.at(TimeOfDay.of(8, 0)).lean() < -0.5f);
        assertTrue(SunShadow.at(TimeOfDay.of(17, 0)).lean() > 0.5f);
    }

    @Test
    void theyAreShortestInTheMiddleOfTheDay() {
        SunShadow noon = SunShadow.at(TimeOfDay.of(12, 30));

        assertEquals(0f, noon.lean(), 0.05f);
        assertTrue(noon.length() < SunShadow.at(TimeOfDay.of(8, 0)).length());
    }

    @Test
    void thereAreNoneAtNight() {
        assertFalse(SunShadow.at(TimeOfDay.of(23, 0)).isVisible());
        assertFalse(SunShadow.at(TimeOfDay.of(5, 0)).isVisible());
    }

    @Test
    void theyComeAndGoWithoutJumps() {
        for (int minute = 0; minute < TimeOfDay.MINUTES_PER_DAY - 1; minute++) {
            float now = SunShadow.at(new TimeOfDay(minute)).strength();
            float next = SunShadow.at(new TimeOfDay(minute + 1)).strength();
            assertTrue(Math.abs(now - next) < 0.05f, "jump at minute " + minute);
        }
    }

    @Test
    void cloudsDimThem() {
        SunShadow noon = SunShadow.at(TimeOfDay.of(12, 0));

        assertEquals(noon.strength() / 2, noon.dimmed(0.5f).strength(), 0.001f);
        assertFalse(noon.dimmed(0f).isVisible());
    }

    @Test
    void wrongValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new SunShadow(0f, -1f, 0f));
        assertThrows(IllegalArgumentException.class, () -> new SunShadow(0f, 1f, 2f));
    }
}
