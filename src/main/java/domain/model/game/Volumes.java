package domain.model.game;

import java.util.Objects;

/**
 * How loud everything is.
 *
 * @param music   music volume, not null
 * @param effects sound effect volume, not null
 */
public record Volumes(Volume music, Volume effects) {

    /** Those of the first time the game runs. */
    public static final Volumes DEFAULT = new Volumes(Volume.DEFAULT, Volume.DEFAULT);

    /** @throws NullPointerException if a volume is null */
    public Volumes {
        Objects.requireNonNull(music, "music");
        Objects.requireNonNull(effects, "effects");
    }
}
