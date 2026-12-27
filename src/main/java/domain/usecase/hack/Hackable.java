package domain.usecase.hack;

import domain.model.hack.HackOrder;

/** A machine that a phone can get into. */
public interface Hackable {

    /** @return true if a phone can get into it now (it works, and nobody controls it yet) */
    boolean canBeHacked();

    /** @return true if it has noticed the player: it does not let the phone in */
    boolean isOnGuard();

    /** The phone is getting in: it stays where it is, harmless, until told otherwise. */
    void connect();

    /**
     * The phone goes away without getting in, and it goes back to its own business.
     *
     * @param alarmed true if it noticed: then it goes after the player
     */
    void disconnect(boolean alarmed);

    /**
     * The phone is in: it does what it is told.
     *
     * @param order not null
     */
    void obey(HackOrder order);
}
