package domain.usecase.input;

import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.usecase.GameContext;
import domain.usecase.GameState;

/** Game over screen: Retry / Quit (back to title). */
public class GameOverInput extends StateInput {

    public static final int RETRY = 0;
    public static final int QUIT = 1;

    public GameOverInput(GameContext game) {
        super(game);
    }

    @Override
    public void handle(GameAction action) {
        moveMenuCursor(action, QUIT, true);

        if (action == GameAction.CONFIRM) {
            if (game.ui.selectedOption == RETRY) {
                game.ui.changeState(GameState.PLAY);
                game.retry();
                game.audio.playMusic(SoundId.MAIN_THEME);
            } else if (game.ui.selectedOption == QUIT) {
                game.ui.changeState(GameState.TITLE);
                game.restart();
            }
        }
    }
}
