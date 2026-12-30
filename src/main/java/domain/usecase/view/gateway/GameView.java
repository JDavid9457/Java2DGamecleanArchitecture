package domain.usecase.view.gateway;

import domain.model.game.GameDimensions;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.time.GameClockUseCase;

/**
 * What everything that is drawn needs to know. The presentation reads it; it
 * does not run the game.
 */
public interface GameView {

    /** @return sizes of the tiles and of the screen */
    GameDimensions dimensions();

    /** @return the player */
    PlayerUseCase player();

    /** @return the time of day */
    GameClockUseCase clock();
}
