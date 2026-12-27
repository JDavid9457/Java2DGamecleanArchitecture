package domain.usecase.time;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.model.game.GameDimensions;
import domain.model.game.GridSize;
import domain.model.save.SaveSection;
import domain.model.time.Daylight;
import domain.model.time.TimeOfDay;
import domain.usecase.FakePorts;
import domain.usecase.GameContext;
import domain.model.game.GameState;
import org.junit.jupiter.api.Test;

class GameClockTest {

    private final GameClock clock = new GameClock();

    private void play(int frames) {
        for (int i = 0; i < frames; i++) {
            clock.tick();
        }
    }

    @Test
    void aNewGameStartsAtEightInTheMorning() {
        assertEquals("08:00", clock.time().toString());
        assertEquals(Daylight.at(GameClock.START), clock.daylight());
    }

    // One second of play (60 frames) is one minute of the day
    @Test
    void oneSecondOfPlayIsOneMinute() {
        play(GameClock.FRAMES_PER_MINUTE - 1);
        assertEquals("08:00", clock.time().toString());

        play(1);
        assertEquals("08:01", clock.time().toString());
    }

    @Test
    void aWholeDayLastsTwentyFourMinutes() {
        play(24 * 60 * GameClock.FRAMES_PER_MINUTE);

        assertEquals(GameClock.START, clock.time());
    }

    @Test
    void advancingChangesTheLightToo() {
        clock.advance(15 * 60);

        assertEquals("23:00", clock.time().toString());
        assertEquals(Daylight.at(TimeOfDay.of(23, 0)), clock.daylight());
        assertThrows(IllegalArgumentException.class, () -> clock.advance(-1));
    }

    @Test
    void theTimeIsKeptInSavedGames() {
        clock.advance(10 * 60 + 30);
        SaveSection saved = new SaveSection();
        clock.writeTo(saved);

        GameClock loaded = new GameClock();
        loaded.readFrom(saved);

        assertEquals("18:30", loaded.time().toString());
    }

    @Test
    void anOlderOrDamagedSaveStartsInTheMorning() {
        GameClock loaded = new GameClock();
        loaded.advance(60);
        loaded.readFrom(new SaveSection());
        assertEquals(GameClock.START, loaded.time());

        loaded.readFrom(new SaveSection().putInt(GameClock.MINUTE, 99999));
        assertEquals(GameClock.START, loaded.time());
    }

    // The clock only moves while playing; a new game puts it back in the morning
    @Test
    void theClockMovesWhilePlayingAndANewGameResetsIt() {
        GameContext game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
        game.ui().changeState(GameState.PLAY);

        for (int i = 0; i < GameClock.FRAMES_PER_MINUTE * 3; i++) {
            game.updateWorld();
        }
        assertEquals("08:03", game.clock().time().toString());

        game.restart();
        assertEquals(GameClock.START, game.clock().time());
    }
}
