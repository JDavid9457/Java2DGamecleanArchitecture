package domain.usecase.monster;

import domain.usecase.entity.Surroundings;

/** One of those who guard the camp of the soldiers. */
public class CampGuard extends Sentry {

    /** @param game the place, not null */
    public CampGuard(Surroundings game) {
        super(game);
    }
}
