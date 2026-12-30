package domain.usecase.input;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import domain.usecase.input.gateway.GameSession;
import domain.model.exceptions.BusinessException;
import domain.model.exceptions.TechnicalException;
import domain.model.game.GameAction;
import domain.model.game.GameState;
import domain.model.game.PointerEvent;
import domain.model.game.SoundId;
import domain.model.save.SlotSummary;
import domain.usecase.save.SaveGameUseCase;

/**
 * The list of saved games: the slots and Back. From the title screen,
 * choosing a slot loads its game; from a save point, it asks whether to save
 * there (or to overwrite the game it has).
 * Works with the keys and with the mouse.
 */
public class SlotsInputUseCase extends StateInputUseCase {

    /** Option of the Back row, under the slots (the slots are options 0..SLOTS-1). */
    public static final int BACK = SaveGameUseCase.SLOTS;

    private final GameSession game;

    public SlotsInputUseCase(MenuDeskUseCase desk, GameSession game) {
        super(desk);
        this.game = Objects.requireNonNull(game, "game");
    }

    /** Opens the list to load a game, from the title screen; the cursor on the last game played. */
    public static void openToLoad(UiStateUseCase ui, SaveGameUseCase saves) {
        open(ui, saves, false);
    }

    /** Opens the list to choose where to save, at a save point; the cursor on the current game's slot. */
    public static void openToSave(UiStateUseCase ui, SaveGameUseCase saves) {
        open(ui, saves, true);
    }

    private static void open(UiStateUseCase ui, SaveGameUseCase saves, boolean toSave) {
        ui.slots = saves.summaries();
        ui.choosingSlotToSave = toSave;
        ui.selectedOption = saves.currentSlot() - 1;
        ui.changeState(GameState.SLOTS);
    }

    @Override
    public void handle(GameAction action) {
        moveMenuCursor(action, BACK, true);
        if (action == GameAction.CONFIRM) {
            confirm();
        } else if (action == GameAction.MENU) {
            back();
        }
    }

    @Override
    public void handlePointer(PointerEvent event) {
        if (pointAtOption(event, true)) {
            confirm();
        }
    }

    private void confirm() {
        int option = ui.selectedOption;
        if (option == BACK) {
            back();
        } else if (ui.choosingSlotToSave) {
            SaveInputUseCase.ask(ui, option + 1);
        } else if (ui.slots.get(option).canLoad()) {
            load(option + 1);
        }
    }

    // A save that fails while loading may leave the game half loaded: it starts again clean
    private void load(int slot) {
        try {
            game.saves().load(slot);
            ui.changeState(GameState.PLAY);
            audio.playMusic(SoundId.MAIN_THEME);
        } catch (BusinessException | TechnicalException e) {
            game.restart();
            ui.slots = game.saves().summaries();
            markDamaged(slot);
        }
    }

    private void markDamaged(int slot) {
        List<SlotSummary> slots = new ArrayList<>(ui.slots);
        slots.set(slot - 1, SlotSummary.damaged(slot));
        ui.slots = List.copyOf(slots);
    }

    private void back() {
        if (ui.choosingSlotToSave) {
            ui.selectedOption = 0;
            ui.changeState(GameState.PLAY);
        } else {
            ui.selectedOption = TitleInputUseCase.LOAD_GAME;
            ui.changeState(GameState.TITLE);
        }
    }
}
