package domain.usecase.input;

import domain.model.game.GameAction;
import domain.usecase.GameContext;
import domain.usecase.GameState;

/** A dialogue box is open: Enter closes it. */
public class DialogueInput extends StateInput {

    public DialogueInput(GameContext game) {
        super(game);
    }

    @Override
    public void handle(GameAction action) {
        if (action == GameAction.CONFIRM) {
            game.ui.gameState = GameState.PLAY;
        }
    }
}
