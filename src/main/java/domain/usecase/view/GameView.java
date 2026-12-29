package domain.usecase.view;

import domain.model.game.GameDimensions;
import domain.usecase.entity.Player;
import domain.usecase.time.GameClock;

/**
 * What everything that is drawn needs to know. The presentation reads it; it
 * does not run the game.
 */
public interface GameView {

    /** @return sizes of the tiles and of the screen */
    GameDimensions dimensions();

    /** @return the player */
    Player player();

    /** @return the time of day */
    GameClock clock();
}
