package domain.usecase.cutscene;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import domain.model.cutscene.Shot;
import domain.model.game.gateway.GameEvents;

/** Plays a scene shot by shot. The player can go on to the next shot, or skip it whole. */
public class CutscenePlayerUseCase {

    private static final Runnable NOTHING = () -> { };

    private final GameEvents events;
    private List<Shot> shots = List.of();
    private Runnable whenOver = NOTHING;
    private int current;
    private int frame;

    /** @param events where the sounds are heard, not null */
    public CutscenePlayerUseCase(GameEvents events) {
        this.events = Objects.requireNonNull(events, "events");
    }

    /**
     * Starts a scene from its first shot.
     *
     * @param scene    its shots, not empty
     * @param whenOver what happens once, when it ends or is skipped, not null
     * @throws IllegalArgumentException if there are no shots
     */
    public void play(List<Shot> scene, Runnable whenOver) {
        if (scene.isEmpty()) {
            throw new IllegalArgumentException("A scene needs shots");
        }
        this.whenOver = Objects.requireNonNull(whenOver, "whenOver");
        shots = List.copyOf(scene);
        show(0);
    }

    private void show(int shot) {
        current = shot;
        frame = 0;
        shots.get(shot).sound().ifPresent(events::playSound);
    }

    /** One frame goes by. */
    public void tick() {
        if (isPlaying() && ++frame >= shots.get(current).frames()) {
            nextShot();
        }
    }

    /** Goes on to the next shot; after the last one, the scene is over. */
    public void nextShot() {
        if (current + 1 < shots.size()) {
            show(current + 1);
        } else {
            skip();
        }
    }

    /** The scene is over. */
    public void skip() {
        if (!isPlaying()) {
            return;
        }
        shots = List.of();
        Runnable then = whenOver;
        whenOver = NOTHING;
        then.run();
    }

    public boolean isPlaying() {
        return !shots.isEmpty();
    }

    /** @return the shot on screen; empty if no scene is being played */
    public Optional<Shot> shot() {
        return isPlaying() ? Optional.of(shots.get(current)) : Optional.empty();
    }

    /** @return frames since the shot started */
    public int frame() {
        return frame;
    }
}
