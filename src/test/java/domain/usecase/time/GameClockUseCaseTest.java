package domain.usecase.time;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.model.game.GameDimensions;
import domain.model.game.GameState;
import domain.model.game.GridSize;
import domain.model.save.SaveSection;
import domain.model.time.Daylight;
import domain.model.time.TimeOfDay;
import domain.usecase.FakePorts;
import domain.usecase.GameContextUseCase;
import org.junit.jupiter.api.Test;

class GameClockUseCaseTest {

    private final GameClockUseCase clock = new GameClockUseCase();

    private void play(int frames) {
        for (int i = 0; i < frames; i++) {
            clock.tick();
        }
    }

    @Test
    void aNewGameStartsAtEightInTheMorning() {
        assertEquals("08:00", clock.time().toString());
        assertEquals(Daylight.at(GameClockUseCase.START), clock.daylight());
    }

    // One second of play (60 frames) is one minute of the day
    @Test
    void oneSecondOfPlayIsOneMinute() {
        play(GameClockUseCase.FRAMES_PER_MINUTE - 1);
        assertEquals("08:00", clock.time().toString());

        play(1);
        assertEquals("08:01", clock.time().toString());
    }

    @Test
    void aWholeDayLastsTwentyFourMinutes() {
        play(24 * 60 * GameClockUseCase.FRAMES_PER_MINUTE);

        assertEquals(GameClockUseCase.START, clock.time());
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

        GameClockUseCase loaded = new GameClockUseCase();
        loaded.readFrom(saved);

        assertEquals("18:30", loaded.time().toString());
    }

    @Test
    void anOlderOrDamagedSaveStartsInTheMorning() {
        GameClockUseCase loaded = new GameClockUseCase();
        loaded.advance(60);
        loaded.readFrom(new SaveSection());
        assertEquals(GameClockUseCase.START, loaded.time());

        loaded.readFrom(new SaveSection().putInt(GameClockUseCase.MINUTE, 99999));
        assertEquals(GameClockUseCase.START, loaded.time());
    }

    // The clock only moves while playing; a new game puts it back in the morning
    @Test
    void theClockMovesWhilePlayingAndANewGameResetsIt() {
        GameContextUseCase game = FakePorts.game(new GameDimensions(48, new GridSize(20, 12)));
        game.ui().changeState(GameState.PLAY);

        for (int i = 0; i < GameClockUseCase.FRAMES_PER_MINUTE * 3; i++) {
            game.updateWorld();
        }
        assertEquals("08:03", game.clock().time().toString());

        game.restart();
        assertEquals(GameClockUseCase.START, game.clock().time());
    }
}
