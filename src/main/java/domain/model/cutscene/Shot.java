package domain.model.cutscene;

import java.util.Objects;
import java.util.Optional;

import domain.model.game.SoundId;
import domain.model.text.gateway.PhraseRepository;

/**
 * One shot of a scene.
 *
 * @param id      what is seen, not null
 * @param frames  how long it lasts, &gt;= 1 (60 a second)
 * @param sound   what is heard as it starts, not null; empty for silence
 * @param caption the words under it, not null; without words for none
 */
public record Shot(ShotId id, int frames, Optional<SoundId> sound, PhraseRepository caption) {

    /** @throws IllegalArgumentException if frames is less than 1 */
    public Shot {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(sound, "sound");
        Objects.requireNonNull(caption, "caption");
        if (frames < 1) {
            throw new IllegalArgumentException("A shot lasts at least a frame, not " + frames);
        }
    }
}
