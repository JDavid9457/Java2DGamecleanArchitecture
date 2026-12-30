package domain.usecase.input;

import domain.model.game.GameAction;
import domain.model.game.GameState;

/** Paused: P resumes the game. */
public class PauseInputUseCase extends StateInputUseCase {

    public PauseInputUseCase(MenuDeskUseCase desk) {
        super(desk);
    }

    @Override
    public void handle(GameAction action) {
        if (action == GameAction.PAUSE) {
            ui.changeState(GameState.PLAY);
        }
    }
}
