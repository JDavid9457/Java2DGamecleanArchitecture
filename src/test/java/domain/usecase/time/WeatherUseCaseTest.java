package domain.usecase.time;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import domain.model.time.TimeOfDay;

/** Clear spells and showers take turns; the rain grows and fades little by little. */
class WeatherUseCaseTest {

    private final WeatherUseCase weatherUseCase = new WeatherUseCase(new Random(3));

    private WeatherUseCase.Change tickUntilChange() {
        for (int i = 0; i < WeatherUseCase.CLEAR_MAX + WeatherUseCase.RAIN_MAX; i++) {
            WeatherUseCase.Change change = weatherUseCase.tick();
            if (change != WeatherUseCase.Change.NONE) {
                return change;
            }
        }
        return WeatherUseCase.Change.NONE;
    }

    @Test
    void aGameStartsWithAClearSky() {
        assertFalse(weatherUseCase.isRaining());
        assertEquals(0f, weatherUseCase.intensity());
    }

    // A game day is 24 minutes of play at 60 frames a second
    private static final int GAME_DAY = 24 * 60 * 60;

    @Test
    void itRainsOnlyAfterOneToTwoGameDays() {
        for (int seed = 0; seed < 20; seed++) {
            WeatherUseCase sky = new WeatherUseCase(new Random(seed));
            int frames = 0;
            while (sky.tick() != WeatherUseCase.Change.STARTED) {
                frames++;
            }

            assertTrue(frames >= GAME_DAY - 1 && frames <= 2 * GAME_DAY, "first shower after " + frames);
        }
    }

    @Test
    void afterAClearSpellItRainsAndThenItStops() {
        assertEquals(WeatherUseCase.Change.STARTED, tickUntilChange());
        assertTrue(weatherUseCase.isRaining());

        assertEquals(WeatherUseCase.Change.STOPPED, tickUntilChange());
        assertFalse(weatherUseCase.isRaining());
    }

    @Test
    void theRainGrowsLittleByLittle() {
        weatherUseCase.startRain(WeatherUseCase.FADE_FRAMES * 10);

        weatherUseCase.tick();
        float justStarted = weatherUseCase.intensity();
        for (int i = 0; i < WeatherUseCase.FADE_FRAMES; i++) {
            weatherUseCase.tick();
        }

        assertTrue(justStarted > 0f && justStarted < 0.1f);
        assertEquals(1f, weatherUseCase.intensity());
    }

    @Test
    void whenItStopsTheDropsFadeAway() {
        weatherUseCase.startRain(WeatherUseCase.FADE_FRAMES * 10);
        for (int i = 0; i < WeatherUseCase.FADE_FRAMES; i++) {
            weatherUseCase.tick();
        }

        weatherUseCase.stopRain();
        weatherUseCase.tick();
        float fading = weatherUseCase.intensity();
        for (int i = 0; i < WeatherUseCase.FADE_FRAMES; i++) {
            weatherUseCase.tick();
        }

        assertTrue(fading > 0.9f);
        assertEquals(0f, weatherUseCase.intensity());
    }

    @Test
    void aNewGameClearsTheSkyAtOnce() {
        weatherUseCase.startRain(100);
        weatherUseCase.tick();

        weatherUseCase.reset();

        assertFalse(weatherUseCase.isRaining());
        assertEquals(0f, weatherUseCase.intensity());
    }

    @Test
    void theHarderItRainsTheStrongerTheWind() {
        TimeOfDay night = TimeOfDay.of(3, 0);
        assertEquals(0f, weatherUseCase.wind(night).strength());
        weatherUseCase.startRain(WeatherUseCase.FADE_FRAMES * 2);
        for (int i = 0; i < WeatherUseCase.FADE_FRAMES; i++) {
            weatherUseCase.tick();
        }

        assertEquals(1f, weatherUseCase.wind(night).strength(), 0.001f);
    }
}
