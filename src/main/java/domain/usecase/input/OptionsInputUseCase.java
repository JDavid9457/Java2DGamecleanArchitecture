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
 * Options menu: Graphics, Sound, Language, Control, End Game and Back.
 * It opens from the title screen and during the game, and leaving it (ESC or
 * "Back") returns to where it was opened from. "End Game" makes no sense on
 * the title screen, so there the cursor skips it.
 *
 * Graphics and Sound have their own pages (and handlers); Control and the
 * end game confirmation are pages of this window (ui.subState). The language
 * changes in its own row: LEFT / RIGHT, Enter or a click.
 *
 * With the mouse: pointing at a row selects it and clicking chooses it.
 */
public class OptionsInputUseCase extends StateInputUseCase {

    // Pages of the options window (ui.subState)
    public static final int TOP_MENU = 0;
    public static final int CONTROLS = 1;
    public static final int END_GAME_CONFIRMATION = 2;

    // Rows of the top menu (ui.selectedOption)
    public static final int GRAPHICS_ROW = 0;
    public static final int SOUND_ROW = 1;
    public static final int LANGUAGE_ROW = 2;
    public static final int CONTROLS_ROW = 3;
    public static final int END_GAME_ROW = 4;
    public static final int BACK_ROW = 5;

    // Rows of the end game confirmation
    public static final int YES = 0;
    public static final int NO = 1;

    private final SettingsUseCase settings;

    /**
     * @param desk     what every menu uses, not null
     * @param settings where the language is changed, not null
     */
    public OptionsInputUseCase(MenuDeskUseCase desk, SettingsUseCase settings) {
        super(desk);
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    /**
     * Opens the options window on its first page.
     *
     * @param ui   the UI state to change, not null
     * @param from where leaving the window returns to: TITLE or PLAY
     * @throws NullPointerException     if ui is null
     * @throws IllegalArgumentException if from is another state
     */
    public static void open(UiStateUseCase ui, GameState from) {
        Objects.requireNonNull(ui, "ui");
        if (from != GameState.TITLE && from != GameState.PLAY) {
            throw new IllegalArgumentException("Options opens only from TITLE or PLAY, not " + from);
        }
        ui.optionsReturnState = from;
        ui.changeState(GameState.OPTIONS);
        ui.subState = TOP_MENU;
        ui.selectedOption = GRAPHICS_ROW;
    }

    @Override
    public void handle(GameAction action) {
        if (action == GameAction.MENU) {
            close();
            return;
        }

        moveMenuCursor(action, lastOption(), true);
        skipHiddenRow(action);
        if (onLanguage() && (action == GameAction.LEFT || action == GameAction.RIGHT)) {
            changeLanguage(action == GameAction.RIGHT ? 1 : -1);
        }

        if (action == GameAction.CONFIRM) {
            confirm();
        }
    }

    private boolean onLanguage() {
        return ui.subState == TOP_MENU && ui.selectedOption == LANGUAGE_ROW;
    }

    private void changeLanguage(int steps) {
        settings.changeLanguage(steps);
        audio.playSoundEffect(SoundId.CURSOR);
    }

    private int lastOption() {
        switch (ui.subState) {
            case TOP_MENU:
                return BACK_ROW;
            case END_GAME_CONFIRMATION:
                return NO;
            default:
                return 0; // Pages with only a "Back" option
        }
    }

    @Override
    public void handlePointer(PointerEvent event) {
        Optional<MenuArea> arrow = clickedArea(event, MenuArea.Kind.STEP);
        if (arrow.isPresent()) {
            ui.selectedOption = arrow.get().option();
            changeLanguage(arrow.get().steps());
        } else if (pointAtOption(event, true)) {
            handle(GameAction.CONFIRM);
        }
    }

    // On the title screen there is no game to end: jump over that row
    private void skipHiddenRow(GameAction action) {
        boolean onHiddenRow = ui.subState == TOP_MENU && ui.selectedOption == END_GAME_ROW;
        if (onHiddenRow && ui.optionsOverTitle()) {
            ui.selectedOption += action == GameAction.UP ? -1 : 1;
        }
    }

    // Back where the window was opened from; on the title, on its "Options" option
    private void close() {
        GameState returnState = ui.optionsReturnState;
        ui.changeState(returnState);
        ui.subState = TOP_MENU;
        ui.selectedOption = returnState == GameState.TITLE ? TitleInputUseCase.OPTIONS : 0;
    }

    private void confirm() {
        switch (ui.subState) {
            case TOP_MENU:
                confirmTopMenu();
                break;
            case CONTROLS:
                ui.subState = TOP_MENU;
                ui.selectedOption = CONTROLS_ROW;
                break;
            case END_GAME_CONFIRMATION:
                confirmEndGame();
                break;
        }
    }

    private void confirmTopMenu() {
        switch (ui.selectedOption) {
            case GRAPHICS_ROW:
                GraphicsInputUseCase.open(ui);
                break;
            case SOUND_ROW:
                SoundInputUseCase.open(ui);
                break;
            case LANGUAGE_ROW:
                changeLanguage(1);
                break;
            case CONTROLS_ROW:
                ui.subState = CONTROLS;
                ui.selectedOption = 0;
                break;
            case END_GAME_ROW:
                ui.subState = END_GAME_CONFIRMATION;
                ui.selectedOption = 0;
                break;
            case BACK_ROW:
                close();
                break;
        }
    }

    private void confirmEndGame() {
        if (ui.selectedOption == YES) {
            ui.subState = TOP_MENU;
            ui.changeState(GameState.TITLE);
        } else if (ui.selectedOption == NO) {
            ui.subState = TOP_MENU;
            ui.selectedOption = END_GAME_ROW;
        }
    }
}
