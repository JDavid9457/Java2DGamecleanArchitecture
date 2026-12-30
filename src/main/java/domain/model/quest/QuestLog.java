package domain.model.quest;

import java.util.Objects;
import java.util.Optional;

/** How far the story has gone. A game from before there was one has no step at all. */
public class QuestLog {

    private QuestStep step;

    /** @return what the player has to do now; empty if this game has no story */
    public Optional<QuestStep> step() {
        return Optional.ofNullable(step);
    }

    /**
     * @param step not null
     * @return true if that is what the player has to do now
     */
    public boolean isAt(QuestStep step) {
        return this.step == Objects.requireNonNull(step, "step");
    }

    /**
     * @param step not null
     * @return true if the story has gone past it; false in a game without a story
     */
    public boolean isDone(QuestStep step) {
        Objects.requireNonNull(step, "step");
        return this.step != null && this.step.compareTo(step) > 0;
    }

    /** @return true while there is something left to do in the story */
    public boolean isRunning() {
        return step != null && step != QuestStep.COMPLETE;
    }

    /** @return true if the player can tell the time: they lost their watch in the crash, and the phone comes later */
    public boolean knowsTheTime() {
        return step == null || step.compareTo(QuestStep.HACK_ROBOT) >= 0;
    }

    /**
     * The story goes on from that step.
     *
     * @param step not null
     */
    public void goTo(QuestStep step) {
        this.step = Objects.requireNonNull(step, "step");
    }

    /**
     * What had to be done is done.
     *
     * @throws IllegalStateException if this game has no story
     */
    public void advance() {
        step = step().orElseThrow(() -> new IllegalStateException("The story has not begun")).next();
    }

    /** No story: before a new game begins. */
    public void clear() {
        step = null;
    }
}
