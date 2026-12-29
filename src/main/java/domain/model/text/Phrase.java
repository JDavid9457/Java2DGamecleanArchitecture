package domain.model.text;

/**
 * Something that is read on the screen. Its words are looked up when they are
 * shown, so what already exists (an item, a neighbour) changes its language too.
 */
@FunctionalInterface
public interface Phrase {

    /** @return the words, in the language of the game now; never null */
    String text();
}
