package domain.usecase.time;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import domain.model.time.TimeOfDay;

/** Clear spells and showers take turns; the rain grows and fades little by little. */
class WeatherTest {

    private final Weather weather = new Weather(new Random(3));

    private Weather.Change tickUntilChange() {
        for (int i = 0; i < Weather.CLEAR_MAX + Weather.RAIN_MAX; i++) {
            Weather.Change change = weather.tick();
            if (change != Weather.Change.NONE) {
                return change;
            }
        }
        return Weather.Change.NONE;
    }

    @Test
    void aGameStartsWithAClearSky() {
        assertFalse(weather.isRaining());
        assertEquals(0f, weather.intensity());
    }

    // A game day is 24 minutes of play at 60 frames a second
    private static final int GAME_DAY = 24 * 60 * 60;

    @Test
    void itRainsOnlyAfterOneToTwoGameDays() {
        for (int seed = 0; seed < 20; seed++) {
            Weather sky = new Weather(new Random(seed));
            int frames = 0;
            while (sky.tick() != Weather.Change.STARTED) {
                frames++;
            }

            assertTrue(frames >= GAME_DAY - 1 && frames <= 2 * GAME_DAY, "first shower after " + frames);
        }
    }

    @Test
    void afterAClearSpellItRainsAndThenItStops() {
        assertEquals(Weather.Change.STARTED, tickUntilChange());
        assertTrue(weather.isRaining());

        assertEquals(Weather.Change.STOPPED, tickUntilChange());
        assertFalse(weather.isRaining());
    }

    @Test
    void theRainGrowsLittleByLittle() {
        weather.startRain(Weather.FADE_FRAMES * 10);

        weather.tick();
        float justStarted = weather.intensity();
        for (int i = 0; i < Weather.FADE_FRAMES; i++) {
            weather.tick();
        }

        assertTrue(justStarted > 0f && justStarted < 0.1f);
        assertEquals(1f, weather.intensity());
    }

    @Test
    void whenItStopsTheDropsFadeAway() {
        weather.startRain(Weather.FADE_FRAMES * 10);
        for (int i = 0; i < Weather.FADE_FRAMES; i++) {
            weather.tick();
        }

        weather.stopRain();
        weather.tick();
        float fading = weather.intensity();
        for (int i = 0; i < Weather.FADE_FRAMES; i++) {
            weather.tick();
        }

        assertTrue(fading > 0.9f);
        assertEquals(0f, weather.intensity());
    }

    @Test
    void aNewGameClearsTheSkyAtOnce() {
        weather.startRain(100);
        weather.tick();

        weather.reset();

        assertFalse(weather.isRaining());
        assertEquals(0f, weather.intensity());
    }

    @Test
    void theHarderItRainsTheStrongerTheWind() {
        TimeOfDay night = TimeOfDay.of(3, 0);
        assertEquals(0f, weather.wind(night).strength());
        weather.startRain(Weather.FADE_FRAMES * 2);
        for (int i = 0; i < Weather.FADE_FRAMES; i++) {
            weather.tick();
        }

        assertEquals(1f, weather.wind(night).strength(), 0.001f);
    }
}
