package domain.usecase.input;

import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.usecase.GameContext;

/**
 * What a key press means in one game state (title, play, trade, ...).
 * Each state has its own subclass, so the rules for a screen live in one place.
 *
 * They change the game through the GameContext (no Swing): the UI state
 * (menus, current screen), the player and the use cases.
 */
public abstract class StateInput {

    // The inventory grid is 5 columns x 4 rows
    private static final int LAST_SLOT_COL = 4;
    private static final int LAST_SLOT_ROW = 3;

    protected final GameContext game;

    protected StateInput(GameContext game) {
        this.game = game;
    }

    public abstract void handle(GameAction action);

    /**
     * Moves the menu cursor (ui.selectedOption) with UP/DOWN, wrapping around
     * between 0 and lastOption.
     */
    protected void moveMenuCursor(GameAction action, int lastOption, boolean playSound) {
        UiState ui = game.ui;

        if (action == GameAction.UP) {
            ui.selectedOption--;
            if (ui.selectedOption < 0) {
                ui.selectedOption = lastOption;
            }
        } else if (action == GameAction.DOWN) {
            ui.selectedOption++;
            if (ui.selectedOption > lastOption) {
                ui.selectedOption = 0;
            }
        } else {
            return;
        }

        if (playSound) {
            game.audio.playSoundEffect(SoundId.CURSOR);
        }
    }

    /** Moves the cursor inside the player's inventory grid. */
    protected void movePlayerSlot(GameAction action) {
        UiState ui = game.ui;
        int[] slot = moveSlot(action, ui.playerSlotCol, ui.playerSlotRow);
        ui.playerSlotCol = slot[0];
        ui.playerSlotRow = slot[1];
    }

    /** Moves the cursor inside the merchant's inventory grid. */
    protected void moveNpcSlot(GameAction action) {
        UiState ui = game.ui;
        int[] slot = moveSlot(action, ui.merchantSlotCol, ui.merchantSlotRow);
        ui.merchantSlotCol = slot[0];
        ui.merchantSlotRow = slot[1];
    }

    private int[] moveSlot(GameAction action, int col, int row) {
        int newCol = col;
        int newRow = row;

        switch (action) {
            case UP:
                newRow = Math.max(row - 1, 0);
                break;
            case DOWN:
                newRow = Math.min(row + 1, LAST_SLOT_ROW);
                break;
            case LEFT:
                newCol = Math.max(col - 1, 0);
                break;
            case RIGHT:
                newCol = Math.min(col + 1, LAST_SLOT_COL);
                break;
            default:
                break;
        }

        if (newCol != col || newRow != row) {
            game.audio.playSoundEffect(SoundId.CURSOR);
        }
        return new int[] { newCol, newRow };
    }
}
