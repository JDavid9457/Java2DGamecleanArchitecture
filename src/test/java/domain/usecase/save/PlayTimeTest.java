package domain.usecase.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import domain.model.save.SaveSection;
import org.junit.jupiter.api.Test;

class PlayTimeTest {

    private final PlayTime time = new PlayTime();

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
        play(PlayTime.FRAMES_PER_SECOND * 75);
        SaveSection section = new SaveSection();
        time.writeTo(section);

        PlayTime loaded = new PlayTime();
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
        assertEquals("0:00:00", PlayTime.format(0));
        assertEquals("1:05:09", PlayTime.format(3909));
        assertThrows(IllegalArgumentException.class, () -> PlayTime.format(-1));
    }
}
