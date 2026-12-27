package domain.usecase.input;

import java.util.Objects;

import domain.model.exceptions.BusinessException;
import domain.model.game.GameAction;
import domain.model.game.GameState;
import domain.model.gateways.GameEvents;
import domain.usecase.entity.Player;

/** Character screen: stats plus inventory. Enter equips or uses the selected item. */
public class CharacterInput extends StateInput {

    private final Player player;
    private final GameEvents events;

    public CharacterInput(MenuDesk desk, Player player, GameEvents events) {
        super(desk);
        this.player = Objects.requireNonNull(player, "player");
        this.events = Objects.requireNonNull(events, "events");
    }

    @Override
    public void handle(GameAction action) {
        if (action == GameAction.CHARACTER) {
            ui.changeState(GameState.PLAY);
        }

        if (action == GameAction.CONFIRM) {
            useSelectedItem();
        }

        movePlayerSlot(action);
    }

    private void useSelectedItem() {
        try {
            player.selectItem(UiState.itemIndexOnSlot(ui.playerSlotCol, ui.playerSlotRow));
        } catch (BusinessException e) {
            // Items with no use (a key...): tell the player, nothing else happens
            events.showMessage(e.getMessage());
        }
    }
}
