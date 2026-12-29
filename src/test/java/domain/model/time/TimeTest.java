package domain.model.time;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TimeTest {

    @Test
    void showsLikeADigitalClock() {
        assertEquals("08:05", TimeOfDay.of(8, 5).toString());
        assertEquals("23:59", TimeOfDay.of(23, 59).toString());
    }

    @Test
    void afterMidnightComesZeroAgain() {
        assertEquals(TimeOfDay.of(0, 0), TimeOfDay.of(23, 59).plusMinutes(1));
        assertEquals(TimeOfDay.of(23, 0), TimeOfDay.of(1, 0).plusMinutes(-120));
        assertEquals(TimeOfDay.of(9, 0), TimeOfDay.of(8, 0).plusMinutes(TimeOfDay.MINUTES_PER_DAY + 60));
    }

    @Test
    void aTimeOutOfRangeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new TimeOfDay(TimeOfDay.MINUTES_PER_DAY));
        assertThrows(IllegalArgumentException.class, () -> new TimeOfDay(-1));
        assertThrows(IllegalArgumentException.class, () -> TimeOfDay.of(24, 0));
        assertThrows(IllegalArgumentException.class, () -> TimeOfDay.of(8, 60));
    }

    @ParameterizedTest
    @CsvSource({ "4,59,NIGHT", "5,0,DAWN", "6,59,DAWN", "7,0,DAY", "16,59,DAY", "17,0,DUSK", "19,59,DUSK",
            "20,0,NIGHT", "0,0,NIGHT" })
    void eachHourBelongsToAPartOfTheDay(int hour, int minute, DayPeriod period) {
        assertEquals(period, TimeOfDay.of(hour, minute).period());
    }

    @Test
    void theDayIsClearAndTheNightIsDark() {
        assertEquals(0f, Daylight.at(TimeOfDay.of(12, 0)).darkness());
        assertEquals(0.75f, Daylight.at(TimeOfDay.of(23, 0)).darkness());
        assertFalse(Daylight.at(TimeOfDay.of(12, 0)).playerLightShows());
        assertTrue(Daylight.at(TimeOfDay.of(23, 0)).playerLightShows());
    }

    // From one minute to the next the light never jumps
    @Test
    void theLightChangesALittleEveryMinute() {
        Daylight previous = Daylight.at(new TimeOfDay(0));
        for (int minute = 1; minute < TimeOfDay.MINUTES_PER_DAY; minute++) {
            Daylight now = Daylight.at(new TimeOfDay(minute));
            assertTrue(Math.abs(now.darkness() - previous.darkness()) <= 0.01f, "jump at minute " + minute);
            previous = now;
        }
    }

    @Test
    void theEveningGetsDarkerUntilNight() {
        float six = Daylight.at(TimeOfDay.of(18, 0)).darkness();
        float seven = Daylight.at(TimeOfDay.of(19, 0)).darkness();
        float eight = Daylight.at(TimeOfDay.of(20, 0)).darkness();
        assertTrue(0f < six && six < seven && seven < eight);
    }
}
