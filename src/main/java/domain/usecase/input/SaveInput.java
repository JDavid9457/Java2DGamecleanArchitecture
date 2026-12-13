package domain.usecase.input;

import domain.model.exceptions.TechnicalException;
import domain.model.game.GameAction;
import domain.model.game.PointerEvent;
import domain.model.game.SoundId;
import domain.model.save.SlotSummary;
import domain.usecase.GameContext;
import domain.usecase.GameState;
import domain.usecase.text.GameText;

/**
 * At a save point, after choosing a slot: "Save your progress in Game 2?"
 * (or "Overwrite Game 2?" if it has a game) Yes / No. Yes saves and shows a
 * notice that closes by itself; No or Escape go back to the list.
 */
public class SaveInput extends StateInput {

    public static final int YES = 0;
    public static final int NO = 1;

    public SaveInput(GameContext game) {
        super(game);
    }

    /**
     * Asks whether to save in the slot. Overwriting a game starts on No, so
     * a quick Enter does not lose it.
     *
     * @param ui    the list of slots is open in it (its summaries are used); not null
     * @param slot  1..number of slots
     */
    public static void ask(UiState ui, int slot) {
        boolean taken = ui.slots.get(slot - 1).status() != SlotSummary.Status.FREE;
        ui.slotToSave = slot;
        ui.currentDialogue = (taken ? GameText.OVERWRITE_QUESTION : GameText.SAVE_QUESTION).formatted(slot);
        ui.selectedOption = taken ? NO : YES;
        ui.gameState = GameState.SAVE;
    }

    // Yes and No are side by side: left and right move too
    @Override
    public void handle(GameAction action) {
        GameAction move = switch (action) {
            case LEFT -> GameAction.UP;
            case RIGHT -> GameAction.DOWN;
            default -> action;
        };
        moveMenuCursor(move, NO, true);
        if (action == GameAction.CONFIRM) {
            confirm();
        } else if (action == GameAction.MENU) {
            backToList();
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
            save(game.ui.slotToSave);
        } else {
            backToList();
        }
    }

    // If saving fails the player is told (and must read it: it waits for Enter); the old save stays
    private void save(int slot) {
        try {
            game.saves().save(slot);
            game.audio.playSoundEffect(SoundId.POWER_UP);
            game.events.showNotice(GameText.GAME_SAVED);
        } catch (TechnicalException e) {
            game.events.showDialogue(GameText.SAVE_FAILED);
        }
    }

    private void backToList() {
        game.ui.selectedOption = game.ui.slotToSave - 1;
        game.ui.gameState = GameState.SLOTS;
    }
}
