package domain.usecase.input;

import domain.model.exceptions.TechnicalException;
import domain.model.game.GameAction;
import domain.model.game.PointerEvent;
import domain.model.game.SoundId;
import domain.usecase.GameContext;
import domain.usecase.GameState;
import domain.usecase.text.GameText;

/**
 * At a save point: "Save your progress? Yes / No". Yes saves the game in the
 * current slot and says whether it worked; No or Escape go back to playing.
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
            save();
        } else {
            close();
        }
    }

    // If saving fails the player is told and keeps playing; the old save stays as it was
    private void save() {
        try {
            game.saves().save(game.saves().currentSlot());
            game.audio.playSoundEffect(SoundId.POWER_UP);
            game.events.showDialogue(GameText.GAME_SAVED);
        } catch (TechnicalException e) {
            game.events.showDialogue(GameText.SAVE_FAILED);
        }
    }

    private void close() {
        game.ui.selectedOption = 0;
        game.ui.gameState = GameState.PLAY;
    }
}
