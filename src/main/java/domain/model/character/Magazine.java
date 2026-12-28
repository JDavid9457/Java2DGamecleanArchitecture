package domain.model.character;

import java.util.Objects;
import java.util.Optional;

import domain.model.game.Ammo;

/** Which special rounds are chosen for the guns, if any; the usual ones of each gun otherwise. */
public final class Magazine {

    private static final Ammo[] KINDS = Ammo.values();

    private Ammo chosen;

    /**
     * Chooses the next kind of special rounds there are some of; after the last one, the usual ones again.
     *
     * @param pouch what is carried, not null
     */
    public void next(Pouch pouch) {
        Objects.requireNonNull(pouch, "pouch");
        int from = chosen == null ? 0 : chosen.ordinal() + 1;
        chosen = null;
        for (int i = from; i < KINDS.length && chosen == null; i++) {
            if (KINDS[i].isSpecialRound() && pouch.count(KINDS[i]) > 0) {
                chosen = KINDS[i];
            }
        }
    }

    /**
     * @param pouch what is carried, not null
     * @return the special rounds chosen, or empty if none are, or there are none left
     */
    public Optional<Ammo> special(Pouch pouch) {
        return Optional.ofNullable(chosen).filter(kind -> pouch.count(kind) > 0);
    }

    /** Back to the usual rounds (a new game). */
    public void clear() {
        chosen = null;
    }
}
