package domain.usecase.vehicle.gateway;

import domain.usecase.entity.EntityUseCase;

/** Something the player can get into and drive. */
public interface Vehicle {

    /**
     * It goes with who drives it.
     *
     * @param driver where it is now, and where it points; not null
     * @param pace   pixels it has moved in this frame, &gt;= 0; 0 if it is standing with the engine on
     */
    void carry(EntityUseCase driver, int pace);

    /**
     * Puts the driver in their seat.
     *
     * @param driver not null
     */
    void seat(EntityUseCase driver);
}
