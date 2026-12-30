package domain.model.errand.gateway;

import java.util.Optional;

/** Something a neighbour wants from the player. */
public interface Errand {

    /** Of someone who wants nothing. */
    Errand NONE = Optional::empty;

    /**
     * The player talks to whoever wants it: they ask for it, remind them of it
     * or, if the player has brought it, take it and reward them.
     *
     * @return what they say; empty if there is nothing (more) to say about it
     */
    Optional<String> talk();
}
