package domain.usecase.entity;

/** Something the player can get into and drive. */
public interface Vehicle {

    /**
     * It goes with who drives it.
     *
     * @param driver where it is now, and where it points; not null
     * @param moving false if it is standing with the engine on
     */
    void carry(Entity driver, boolean moving);

    /**
     * Puts the driver in their seat.
     *
     * @param driver not null
     */
    void seat(Entity driver);
}
