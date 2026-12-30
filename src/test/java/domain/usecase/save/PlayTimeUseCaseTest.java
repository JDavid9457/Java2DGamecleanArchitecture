package domain.usecase.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.model.save.SaveSection;
import org.junit.jupiter.api.Test;

class PlayTimeUseCaseTest {

    private final PlayTimeUseCase time = new PlayTimeUseCase();

    private void play(int frames) {
        for (int i = 0; i < frames; i++) {
            time.tick();
        }
    }

    @Test
    void sixtyFramesAreOneSecond() {
        play(59);
        assertEquals(0, time.seconds());
        play(1);
        assertEquals(1, time.seconds());
    }

    @Test
    void theTimeIsSavedAndLoadedBack() {
        play(PlayTimeUseCase.FRAMES_PER_SECOND * 75);
        SaveSection section = new SaveSection();
        time.writeTo(section);

        PlayTimeUseCase loaded = new PlayTimeUseCase();
        loaded.readFrom(section);

        assertEquals(75, loaded.seconds());
    }

    @Test
    void anOlderSaveOrANewGameStartFromZero() {
        play(600);
        time.readFrom(new SaveSection());
        assertEquals(0, time.seconds());

        play(600);
        time.reset();
        assertEquals(0, time.seconds());
    }

    @Test
    void formatShowsHoursMinutesAndSeconds() {
        assertEquals("0:00:00", PlayTimeUseCase.format(0));
        assertEquals("1:05:09", PlayTimeUseCase.format(3909));
        assertThrows(IllegalArgumentException.class, () -> PlayTimeUseCase.format(-1));
    }
}
