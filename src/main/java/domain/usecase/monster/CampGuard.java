package domain.usecase.monster;

import domain.contracts.Surroundings;

/** One of those who guard the camp of the soldiers. */
public class CampGuard extends Sentry {

    /** @param game the place, not null */
    public CampGuard(Surroundings game) {
        super(game);
    }
}
