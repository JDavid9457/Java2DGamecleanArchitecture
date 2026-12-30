package domain.usecase.input;

import java.util.Optional;

import domain.model.game.GameAction;
import domain.model.game.PointerEvent;
import domain.model.game.SoundId;
import domain.model.game.gateway.AudioPort;
import domain.model.menu.MenuArea;

/**
 * What a key press means in one game state (title, play, trade, ...).
 * Each state has its own subclass, so the rules for a screen live in one place.
 *
 * Each one receives the menus (see {@link MenuDeskUseCase}) and only the parts of the
 * game that its screen changes.
 */
public abstract class StateInputUseCase {

    // The inventory grid is 5 columns x 4 rows
    private static final int LAST_SLOT_COL = 4;
    private static final int LAST_SLOT_ROW = 3;

    protected final UiStateUseCase ui;
    protected final AudioPort audio;

    protected StateInputUseCase(MenuDeskUseCase desk) {
        this.ui = desk.ui();
        this.audio = desk.audio();
    }

    public abstract void handle(GameAction action);

    /**
     * What a mouse event means in this state. By default nothing: each screen
     * that supports the mouse overrides it.
     *
     * @param event the mouse event, in game pixels; not null
     */
    public void handlePointer(PointerEvent event) {
        // The mouse does nothing on this screen yet
    }

    /**
     * Moves the menu cursor to the option under the pointer, if there is one.
     *
     * @return true if the event was a click on an option: the caller then confirms it
     */
    protected boolean pointAtOption(PointerEvent event, boolean playSound) {
        Optional<MenuArea> area = ui.menuAreaAt(event.x(), event.y());
        if (area.isEmpty() || area.get().kind() != MenuArea.Kind.OPTION) {
            return false;
        }
        selectOption(area.get().option(), playSound);
        return event.isClick();
    }

    /** Moves the menu cursor to an option; the click is heard only if it really moved. */
    protected void selectOption(int option, boolean playSound) {
        if (option != ui.selectedOption) {
            ui.selectedOption = option;
            if (playSound) {
                audio.playSoundEffect(SoundId.CURSOR);
            }
        }
    }

    /**
     * @return the area of this kind under a click, or empty if the event is
     *         not a click or there is no such area under it
     */
    protected Optional<MenuArea> clickedArea(PointerEvent event, MenuArea.Kind kind) {
        if (!event.isClick()) {
            return Optional.empty();
        }
        return ui.menuAreaAt(event.x(), event.y()).filter(area -> area.kind() == kind);
    }

    /**
     * Moves the menu cursor (ui.selectedOption) with UP/DOWN, wrapping around
     * between 0 and lastOption.
     */
    protected void moveMenuCursor(GameAction action, int lastOption, boolean playSound) {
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
            audio.playSoundEffect(SoundId.CURSOR);
        }
    }

    /** Moves the cursor inside the player's inventory grid. */
    protected void movePlayerSlot(GameAction action) {
        int[] slot = moveSlot(action, ui.playerSlotCol, ui.playerSlotRow);
        ui.playerSlotCol = slot[0];
        ui.playerSlotRow = slot[1];
    }

    /** Moves the cursor inside the merchant's inventory grid. */
    protected void moveNpcSlot(GameAction action) {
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
            audio.playSoundEffect(SoundId.CURSOR);
        }
        return new int[] { newCol, newRow };
    }
}
