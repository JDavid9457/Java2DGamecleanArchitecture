package domain.usecase.input;

import domain.model.exceptions.BusinessException;
import domain.model.game.GameAction;
import domain.usecase.GameContext;
import domain.usecase.GameState;

/** Character screen: stats plus inventory. Enter equips or uses the selected item. */
public class CharacterInput extends StateInput {

    public CharacterInput(GameContext game) {
        super(game);
    }

    @Override
    public void handle(GameAction action) {
        if (action == GameAction.CHARACTER) {
            game.ui.changeState(GameState.PLAY);
        }

        if (action == GameAction.CONFIRM) {
            useSelectedItem();
        }

        movePlayerSlot(action);
    }

    private void useSelectedItem() {
        try {
            game.player().selectItem(UiState.itemIndexOnSlot(game.ui.playerSlotCol, game.ui.playerSlotRow));
        } catch (BusinessException e) {
            // Items with no use (a key...): tell the player, nothing else happens
            game.events.showMessage(e.getMessage());
        }
    }
}
