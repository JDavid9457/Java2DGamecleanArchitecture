package domain.usecase.input;

import java.util.Objects;
import java.util.Optional;

import domain.model.game.GameAction;
import domain.model.game.GameState;
import domain.model.game.PointerEvent;
import domain.model.game.SoundId;
import domain.model.menu.MenuArea;
import domain.usecase.settings.SettingsUseCase;

/**
 * Graphics page: full screen on/off and the window size (LEFT/RIGHT).
 * It opens from the options window, and "Back" (or ESC) returns to it.
 * With the mouse: clicking a row chooses it, and the arrows around the
 * window size make it smaller or bigger.
 */
public class GraphicsInputUseCase extends StateInputUseCase {

    // Rows of the page (ui.selectedOption)
    public static final int FULL_SCREEN_ROW = 0;
    public static final int WINDOW_SIZE_ROW = 1;
    public static final int BACK_ROW = 2;

    private final SettingsUseCase settings;

    public GraphicsInputUseCase(MenuDeskUseCase desk, SettingsUseCase settings) {
        super(desk);
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    /**
     * Opens the Graphics page.
     *
     * @param ui the UI state to change, not null
     * @throws NullPointerException if ui is null
     */
    public static void open(UiStateUseCase ui) {
        Objects.requireNonNull(ui, "ui");
        ui.changeState(GameState.GRAPHICS);
        ui.selectedOption = FULL_SCREEN_ROW;
    }

    @Override
    public void handle(GameAction action) {
        if (action == GameAction.MENU) {
            back();
            return;
        }
        moveMenuCursor(action, BACK_ROW, true);

        if (ui.selectedOption == WINDOW_SIZE_ROW && (action == GameAction.LEFT || action == GameAction.RIGHT)) {
            changeWindowSize(action == GameAction.RIGHT ? 1 : -1);
        }
        if (action == GameAction.CONFIRM) {
            confirm();
        }
    }

    @Override
    public void handlePointer(PointerEvent event) {
        Optional<MenuArea> arrow = clickedArea(event, MenuArea.Kind.STEP);
        if (arrow.isPresent()) {
            ui.selectedOption = arrow.get().option();
            changeWindowSize(arrow.get().steps());
        } else if (pointAtOption(event, true)) {
            handle(GameAction.CONFIRM);
        }
    }

    private void changeWindowSize(int steps) {
        if (settings.changeWindowSize(steps)) {
            audio.playSoundEffect(SoundId.CURSOR);
        }
    }

    private void confirm() {
        switch (ui.selectedOption) {
            case FULL_SCREEN_ROW:
                settings.toggleFullScreen();
                audio.playSoundEffect(SoundId.CURSOR);
                break;
            case WINDOW_SIZE_ROW:
                // ENTER also works: one size bigger, or back to the smallest after the biggest
                if (!settings.changeWindowSize(1)) {
                    settings.changeWindowSize(-settings.windowSize().ordinal());
                }
                audio.playSoundEffect(SoundId.CURSOR);
                break;
            case BACK_ROW:
                back();
                break;
            default:
                break;
        }
    }

    // The cursor goes back to the "Graphics" option of the options window
    private void back() {
        ui.changeState(GameState.OPTIONS);
        ui.selectedOption = OptionsInputUseCase.GRAPHICS_ROW;
    }
}
