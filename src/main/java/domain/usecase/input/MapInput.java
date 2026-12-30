package domain.usecase.input;

import domain.model.game.GameAction;
import domain.model.game.GameState;

/** Explored map screen: M or Esc returns to the game. */
public class MapInput extends StateInput {

    public MapInput(MenuDesk desk) {
        super(desk);
    }

    @Override
    public void handle(GameAction action) {
        if (action == GameAction.MAP || action == GameAction.MENU) {
            ui.changeState(GameState.PLAY);
        }
    }
}
