package domain.usecase.cutscene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import domain.model.cutscene.Shot;
import domain.model.cutscene.ShotId;
import domain.model.game.SoundId;
import domain.usecase.FakePorts;

/** A scene goes shot by shot, each with its sound, and says once that it is over. */
class CutscenePlayerUseCaseTest {

    private final FakePorts.Events events = new FakePorts.Events();
    private final CutscenePlayerUseCase player = new CutscenePlayerUseCase(events);
    private int timesOver;

    private void playTwoShots() {
        player.play(List.of(new Shot(ShotId.CABIN, 3, Optional.of(SoundId.JET), () -> "one"),
                new Shot(ShotId.CRASH, 2, Optional.of(SoundId.PLANE_CRASH), () -> "two")), () -> timesOver++);
    }

    private ShotId now() {
        return player.shot().orElseThrow().id();
    }

    @Test
    void eachShotLastsItsFramesAndThenTheSceneIsOver() {
        playTwoShots();
        player.tick();
        player.tick();
        assertEquals(ShotId.CABIN, now());
        assertEquals(2, player.frame());

        player.tick();
        assertEquals(ShotId.CRASH, now());
        assertEquals(0, player.frame());
        assertEquals(List.of(SoundId.JET, SoundId.PLANE_CRASH), events.sounds);

        player.tick();
        player.tick();
        player.tick();
        assertFalse(player.isPlaying());
        assertEquals(1, timesOver);
    }

    @Test
    void enterGoesOnAndTheLastOneEndsIt() {
        playTwoShots();

        player.nextShot();
        assertEquals(ShotId.CRASH, now());

        player.nextShot();
        assertEquals(1, timesOver);
    }

    @Test
    void itIsSkippedWholeOnlyOnce() {
        playTwoShots();

        player.skip();
        player.skip();

        assertEquals(1, timesOver);
        assertTrue(player.shot().isEmpty());
    }

    @Test
    void aSceneNeedsShotsAndTheyLastSomething() {
        List<Shot> none = List.of();
        assertThrows(IllegalArgumentException.class, () -> player.play(none, () -> { }));
        Optional<SoundId> silence = Optional.empty();
        assertThrows(IllegalArgumentException.class, () -> new Shot(ShotId.BLACK, 0, silence, () -> ""));
    }
}
