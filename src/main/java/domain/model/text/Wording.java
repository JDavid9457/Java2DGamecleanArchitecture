package domain.model.text;

import java.util.Arrays;
import java.util.List;

/** A phrase of the {@link Phrasebook}, found by its name. Implemented by the enums that list the texts of the game. */
public interface Wording extends Phrase {

    /** Between two pages of a dialogue. */
    String PAGE = "\f";

    /** @return the key of this text in the files of the languages, never null */
    String name();

    /** @return the words; those of a text with several lines, as the pages of one dialogue */
    @Override
    default String text() {
        return String.join(PAGE, lines());
    }

    /** @return each of the things that may be said, or the only one; never empty */
    default List<String> lines() {
        return Phrasebook.current().lines(name());
    }

    /**
     * @param values what goes in each %s and %d; a {@link Phrase} goes as its words
     * @return the words now, with the values in their place
     */
    default String formatted(Object... values) {
        return text().formatted(Arrays.stream(values)
                .map(value -> value instanceof Phrase phrase ? phrase.text() : value).toArray());
    }

    /**
     * @param values what goes in each %s and %d
     * @return the same as {@link #formatted}, but put together each time it is read
     */
    default Phrase with(Object... values) {
        return () -> formatted(values);
    }
}
