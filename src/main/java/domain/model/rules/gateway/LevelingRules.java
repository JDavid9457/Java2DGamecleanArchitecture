package domain.model.rules.gateway;

import domain.model.character.CharacterProgress;

/** Contract for when and how a character levels up. */
public interface LevelingRules {

    /**
     * @param progress the character's current progress, not null
     * @return true if the character has enough experience to level up
     * @throws NullPointerException if progress is null
     */
    boolean canLevelUp(CharacterProgress progress);

    /**
     * Applies one level up.
     *
     * @param progress the character's current progress, not null; must satisfy
     *                 {@link #canLevelUp(CharacterProgress)}
     * @return a new progress with the next level and improved stats;
     *         the given progress is not modified
     * @throws NullPointerException     if progress is null
     * @throws IllegalArgumentException if the character cannot level up yet
     */
    CharacterProgress levelUp(CharacterProgress progress);
}
