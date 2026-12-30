package domain.model.hack.gateway;

import java.util.Optional;

import domain.model.hack.HackOrder;
import domain.model.hack.HackTechnique;
import domain.model.pathfinding.GridPoint;

/** A machine that a phone can get into. */
public interface Hackable {

    /** @return true if a phone can get into it now (it works, and nobody controls it yet) */
    boolean canBeHacked();

    /** @return true if it has noticed the player: it does not let the phone in */
    boolean isOnGuard();

    /** @return the way in that forgives more mistakes with it; empty if they are all the same */
    default Optional<HackTechnique> weakSpot() {
        return Optional.empty();
    }

    /** The phone is getting in: it stays where it is, harmless, until told otherwise. */
    void connect();

    /**
     * The phone goes away without getting in, and it goes back to its own business.
     *
     * @param alarmed true if it noticed: then it goes after the player
     */
    void disconnect(boolean alarmed);

    /** The phone is in: it is on the player's side for good, and begins by protecting them. */
    void takeOver();

    /** @return true while it does what the phone says */
    boolean isUnderControl();

    /** @return true if a repair would do it any good */
    boolean isDamaged();

    /**
     * Under control, it does what it is told.
     *
     * @param order not null; {@link HackOrder#GO_TO} without a place means "stay where you are"
     */
    void obey(HackOrder order);

    /**
     * Under control, it walks to a tile and guards it.
     *
     * @param place tile of its map, not null
     */
    void goTo(GridPoint place);
}
