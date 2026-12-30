package domain.usecase.input;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import domain.model.game.GameAction;
import domain.model.game.GameState;
import domain.model.game.PointerEvent;
import domain.model.game.SoundId;
import domain.model.menu.MenuArea;
import domain.model.workshop.WorkshopRow;
import domain.usecase.workshop.Workshop;

/**
 * The workshop: up and down choose what to change, left and right the weapon,
 * and Enter does it. Esc or X go back to the inventory. With the mouse:
 * clicking a row does it, and the arrows change the weapon.
 */
public class WorkshopInput extends StateInput {

    private final Workshop workshop;

    /**
     * @param desk     menus and sounds, not null
     * @param workshop what it changes, not null
     */
    public WorkshopInput(MenuDesk desk, Workshop workshop) {
        super(desk);
        this.workshop = Objects.requireNonNull(workshop, "workshop");
    }

    /** @param ui the UI state to change, not null */
    public static void open(UiState ui) {
        ui.changeState(GameState.WORKSHOP);
        ui.selectedOption = 0;
    }

    @Override
    public void handle(GameAction action) {
        switch (action) {
            case MENU, CHANGE_ROUNDS -> ui.changeState(GameState.CHARACTER);
            case CHARACTER -> ui.changeState(GameState.PLAY);
            case LEFT -> turnTo(-1);
            case RIGHT -> turnTo(1);
            case CONFIRM -> chooseRow();
            default -> moveMenuCursor(action, workshop.rows().size() - 1, true);
        }
    }

    @Override
    public void handlePointer(PointerEvent event) {
        Optional<MenuArea> arrow = clickedArea(event, MenuArea.Kind.STEP);
        if (arrow.isPresent()) {
            turnTo(arrow.get().steps());
        } else if (pointAtOption(event, true)) {
            chooseRow();
        }
    }

    // Another weapon may have fewer rows
    private void turnTo(int steps) {
        workshop.turnTo(steps);
        ui.selectedOption = Math.clamp(ui.selectedOption, 0, Math.max(0, workshop.rows().size() - 1));
        audio.playSoundEffect(SoundId.CURSOR);
    }

    private void chooseRow() {
        List<WorkshopRow> rows = workshop.rows();
        if (ui.selectedOption < rows.size()) {
            workshop.choose(rows.get(ui.selectedOption));
        }
    }
}
