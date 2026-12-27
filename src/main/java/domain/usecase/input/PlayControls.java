package domain.usecase.input;

import domain.usecase.entity.Player;
import domain.usecase.hack.Hacking;
import domain.usecase.time.GameClock;
import domain.usecase.time.Weather;

/**
 * What the keys change while playing.
 */
public interface PlayControls {

    /** @return the player */
    Player player();

    /** @return the time of day */
    GameClock clock();

    /** @return the weather: clear or raining */
    Weather weather();

    /** @return getting into robots with the phone */
    Hacking hacking();

    /** Reads the tiles of the current map again. */
    void reloadMap();
}
