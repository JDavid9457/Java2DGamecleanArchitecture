package domain.usecase.entity;

import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * What a character says out loud, shown for a moment in a bubble over its
 * head. A remark waits until the character has been quiet for a while, so
 * nobody talks all the time; saying something (a cry of pain...) is at once.
 */
public class SpeechUseCase {

    /** How long a line stays over the head: 3 seconds. */
    public static final int SHOW_FRAMES = 3 * 60;
    /** After speaking, a remark waits 8 seconds of quiet. */
    public static final int QUIET_FRAMES = 8 * 60;

    private String line;
    private int framesLeft;
    private int quietLeft;

    /**
     * Says it now, over whatever it was saying.
     *
     * @param text what it says, not blank
     * @throws IllegalArgumentException if text is null or blank
     */
    public void say(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("A line needs words");
        }
        line = text;
        framesLeft = SHOW_FRAMES;
        quietLeft = SHOW_FRAMES + QUIET_FRAMES;
    }

    /**
     * Says one of the lines, picked at random, only if it has been quiet for a while.
     *
     * @param lines  what it may say; nothing is said if there are none
     * @param random picks the line, not null
     * @return true if it spoke
     */
    public boolean remark(List<String> lines, RandomGenerator random) {
        if (quietLeft > 0 || lines.isEmpty()) {
            return false;
        }
        say(lines.get(random.nextInt(lines.size())));
        return true;
    }

    /** One frame went by: the bubble fades after its time. */
    public void tick() {
        if (framesLeft > 0 && --framesLeft == 0) {
            line = null;
        }
        if (quietLeft > 0) {
            quietLeft--;
        }
    }

    /** @return what it is saying now, if anything */
    public Optional<String> line() {
        return Optional.ofNullable(line);
    }
}
