package domain.usecase.input;

import java.util.Objects;

import domain.model.exceptions.TechnicalException;
import domain.model.game.GameAction;
import domain.model.game.GameState;
import domain.model.game.PointerEvent;
import domain.model.game.SoundId;
import domain.model.game.gateway.GameEvents;
import domain.model.save.SlotSummary;
import domain.model.text.GameText;
import domain.usecase.save.SaveGameUseCase;

/**
 * At a save point, after choosing a slot: "Save your progress in Game 2?"
 * (or "Overwrite Game 2?" if it has a game) Yes / No. Yes saves and shows a
 * notice that closes by itself; No or Escape go back to the list.
 */
public class SaveInputUseCase extends StateInputUseCase {

    public static final int YES = 0;
    public static final int NO = 1;

    private final SaveGameUseCase saves;
    private final GameEvents events;

    public SaveInputUseCase(MenuDeskUseCase desk, SaveGameUseCase saves, GameEvents events) {
        super(desk);
        this.saves = Objects.requireNonNull(saves, "saves");
        this.events = Objects.requireNonNull(events, "events");
    }

    /**
     * Asks whether to save in the slot. Overwriting a game starts on No, so
     * a quick Enter does not lose it.
     *
     * @param ui    the list of slots is open in it (its summaries are used); not null
     * @param slot  1..number of slots
     */
    public static void ask(UiStateUseCase ui, int slot) {
        boolean taken = ui.slots.get(slot - 1).status() != SlotSummary.Status.FREE;
        ui.slotToSave = slot;
        ui.setDialogue((taken ? GameText.OVERWRITE_QUESTION.text() : GameText.SAVE_QUESTION.text()).formatted(slot));
        ui.selectedOption = taken ? NO : YES;
        ui.changeState(GameState.SAVE);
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
        if (ui.selectedOption == YES) {
            save(ui.slotToSave);
        } else {
            backToList();
        }
    }

    // If saving fails the player is told (and must read it: it waits for Enter); the old save stays
    private void save(int slot) {
        try {
            saves.save(slot);
            audio.playSoundEffect(SoundId.POWER_UP);
            events.showNotice(GameText.GAME_SAVED.text());
        } catch (TechnicalException e) {
            events.showDialogue(GameText.SAVE_FAILED.text());
        }
    }

    private void backToList() {
        ui.selectedOption = ui.slotToSave - 1;
        ui.changeState(GameState.SLOTS);
    }
}
