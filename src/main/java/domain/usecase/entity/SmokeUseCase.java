package domain.usecase.entity;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.entity.ParticleStyle;
import domain.model.geometry.Velocity;

/** A puff of smoke: it goes up from whatever is damaged, and never falls. */
public class SmokeUseCase extends ParticleUseCase {

    private static final ParticleStyle GREY = new ParticleStyle(0x6E6E76, 9, 1, 34);
    private static final Velocity UP = new Velocity(0, -1);

    /**
     * @param game   the place, not null
     * @param origin what gives off smoke, not null
     */
    public SmokeUseCase(Surroundings game, EntityUseCase origin) {
        super(game, origin, GREY, UP);
    }

    @Override
    protected Velocity pulled(Velocity before) {
        return before;
    }
}
