package domain.model.character;

import java.util.Objects;

/**
 * Everything that changes when a character levels up. Immutable:
 * leveling up returns a new CharacterProgress.
 *
 * @param experience level and experience, not null
 * @param stats      base stats, not null
 */
public record CharacterProgress(Experience experience, CoreStats stats) {

    /**
     * @throws NullPointerException if experience or stats is null
     */
    public CharacterProgress {
        Objects.requireNonNull(experience, "experience");
        Objects.requireNonNull(stats, "stats");
    }
}
