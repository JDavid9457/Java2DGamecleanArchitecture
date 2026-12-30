package domain.usecase.input.gateway;

import domain.usecase.entity.PlayerUseCase;
import domain.usecase.hack.HackingUseCase;
import domain.usecase.time.GameClockUseCase;
import domain.usecase.time.WeatherUseCase;

/**
 * What the keys change while playing.
 */
public interface PlayControls {

    /** @return the player */
    PlayerUseCase player();

    /** @return the time of day */
    GameClockUseCase clock();

    /** @return the weather: clear or raining */
    WeatherUseCase weather();

    /** @return getting into robots with the phone */
    HackingUseCase hacking();

    /** Reads the tiles of the current map again. */
    void reloadMap();
}
