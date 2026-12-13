package domain.model.save;

import java.util.Map;
import java.util.Objects;

/**
 * Everything kept in one saved game: one section per part of the game,
 * under the part's name, and the version of the save format. Immutable.
 *
 * @param version  format version, &gt;= 1; lets newer games convert old saves
 * @param sections the sections by name, not null (copied)
 */
public record SaveGame(int version, Map<String, SaveSection> sections) {

    /**
     * @throws IllegalArgumentException if version is less than 1
     * @throws NullPointerException     if sections, a name or a section is null
     */
    public SaveGame {
        if (version < 1) {
            throw new IllegalArgumentException("version must be >= 1 but was " + version);
        }
        sections = Map.copyOf(Objects.requireNonNull(sections, "sections"));
    }

    /** @return the section with that name, or an empty one if the save has none (an older save) */
    public SaveSection section(String name) {
        SaveSection section = sections.get(name);
        return section != null ? section : new SaveSection();
    }
}
