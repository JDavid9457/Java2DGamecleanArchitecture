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
import domain.usecase.workshop.WorkshopUseCase;

/**
 * The workshop: up and down choose what to change, left and right the weapon,
 * and Enter does it. Esc or X go back to the inventory, or to the shop. With the mouse:
 * clicking a row does it, and the arrows change the weapon.
 */
public class WorkshopInputUseCase extends StateInputUseCase {

    private final WorkshopUseCase workshopUseCase;

    /**
     * @param desk            menus and sounds, not null
     * @param workshopUseCase what it changes, not null
     */
    public WorkshopInputUseCase(MenuDeskUseCase desk, WorkshopUseCase workshopUseCase) {
        super(desk);
        this.workshopUseCase = Objects.requireNonNull(workshopUseCase, "workshop");
    }

    /** @param ui the UI state to change, not null */
    public static void open(UiStateUseCase ui) {
        ui.changeState(GameState.WORKSHOP);
        ui.selectedOption = 0;
    }

    @Override
    public void handle(GameAction action) {
        switch (action) {
            case MENU, CHANGE_ROUNDS -> goBack();
            case CHARACTER -> ui.changeState(GameState.PLAY);
            case LEFT -> turnTo(-1);
            case RIGHT -> turnTo(1);
            case CONFIRM -> chooseRow();
            default -> moveMenuCursor(action, workshopUseCase.rows().size() - 1, true);
        }
    }

    private void goBack() {
        ui.changeState(workshopUseCase.isAtTheShop() ? GameState.TRADE : GameState.CHARACTER);
        ui.selectedOption = 0;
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
        workshopUseCase.turnTo(steps);
        ui.selectedOption = Math.clamp(ui.selectedOption, 0, Math.max(0, workshopUseCase.rows().size() - 1));
        audio.playSoundEffect(SoundId.CURSOR);
    }

    private void chooseRow() {
        List<WorkshopRow> rows = workshopUseCase.rows();
        if (ui.selectedOption < rows.size()) {
            workshopUseCase.choose(rows.get(ui.selectedOption));
        }
    }
}
