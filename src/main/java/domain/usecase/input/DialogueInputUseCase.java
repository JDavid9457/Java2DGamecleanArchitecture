package domain.usecase.input;

import domain.model.game.GameAction;

/** A dialogue box is open: Enter turns the page and, after the last one, closes it (a notice also closes by itself). */
public class DialogueInputUseCase extends StateInputUseCase {

    public DialogueInputUseCase(MenuDeskUseCase desk) {
        super(desk);
    }

    @Override
    public void handle(GameAction action) {
        if (action == GameAction.CONFIRM || action == GameAction.MENU) {
            ui.turnPage();
        }
    }
}
