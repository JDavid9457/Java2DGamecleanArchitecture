package domain.usecase.monster;

import domain.usecase.entity.gateway.Surroundings;

/** One of those who guard the camp of the soldiers. */
public class CampGuardUseCase extends SentryUseCase {

    /** @param game the place, not null */
    public CampGuardUseCase(Surroundings game) {
        super(game);
    }
}
