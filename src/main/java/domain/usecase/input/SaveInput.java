package domain.usecase.input;

import domain.model.game.GameAction;
import domain.model.game.PointerEvent;
import domain.usecase.GameContext;
import domain.usecase.GameState;

/**
 * At a save point: "Save your progress? Yes / No". Yes opens the list of
 * slots to choose where; No or Escape go back to playing.
 */
public class SaveInput extends StateInput {

    public static final int YES = 0;
    public static final int NO = 1;

    public SaveInput(GameContext game) {
        super(game);
    }

    @Override
    public void handle(GameAction action) {
        moveMenuCursor(action, NO, true);
        if (action == GameAction.CONFIRM) {
            confirm();
        } else if (action == GameAction.MENU) {
            close();
        }
    }

    @Override
    public void handlePointer(PointerEvent event) {
        if (pointAtOption(event, true)) {
            confirm();
        }
    }

    private void confirm() {
        if (game.ui.selectedOption == YES) {
            SlotsInput.openToSave(game);
        } else {
            close();
        }
    }

    private void close() {
        game.ui.selectedOption = 0;
        game.ui.gameState = GameState.PLAY;
    }
}
