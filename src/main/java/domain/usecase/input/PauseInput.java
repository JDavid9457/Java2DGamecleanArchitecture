package domain.usecase.input;

import domain.model.game.GameAction;
import domain.usecase.GameContext;
import domain.usecase.GameState;

/** Paused: P resumes the game. */
public class PauseInput extends StateInput {

    public PauseInput(GameContext game) {
        super(game);
    }

    @Override
    public void handle(GameAction action) {
        if (action == GameAction.PAUSE) {
            game.ui.changeState(GameState.PLAY);
        }
    }
}
