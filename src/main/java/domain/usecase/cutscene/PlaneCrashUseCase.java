package domain.usecase.cutscene;

import java.util.List;
import java.util.Optional;

import domain.model.cutscene.Shot;
import domain.model.cutscene.ShotId;
import domain.model.game.SoundId;
import domain.model.text.gateway.PhraseRepository;
import domain.model.text.StoryText;

/** How it all begins: the engineer's plane is shot down over the country at war, and Don Rogelio sees it fall. */
public final class PlaneCrashUseCase {

    private static final PhraseRepository SILENCE = () -> "";

    /** The shots, in order; their length in frames. */
    public static final List<Shot> SHOTS = List.of(
            shot(ShotId.CABIN, 280, SoundId.JET, StoryText.SCENE_CABIN),
            shot(ShotId.WINDOW, 330, SoundId.MISSILE, StoryText.SCENE_WINDOW),
            shot(ShotId.IMPACT, 100, SoundId.EXPLOSION, StoryText.SCENE_IMPACT),
            shot(ShotId.FALLING, 240, SoundId.PLANE_FALL, SILENCE),
            shot(ShotId.WITNESS, 270, SoundId.PLANE_FALL, StoryText.SCENE_WITNESS),
            shot(ShotId.CRASH, 280, SoundId.PLANE_CRASH, SILENCE),
            shot(ShotId.BICYCLE, 330, SoundId.BICYCLE_BELL, StoryText.SCENE_BICYCLE),
            new Shot(ShotId.BLACK, 170, Optional.empty(), StoryText.SCENE_DAYS_LATER));

    private PlaneCrashUseCase() {
    }

    private static Shot shot(ShotId id, int frames, SoundId sound, PhraseRepository caption) {
        return new Shot(id, frames, Optional.of(sound), caption);
    }
}
