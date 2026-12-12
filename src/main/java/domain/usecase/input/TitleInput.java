package domain.usecase.input;

import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.usecase.GameContext;
import domain.usecase.GameState;

/** Title screen: New Game / Load Game / Graphics / Quit. */
public class TitleInput extends StateInput {

    // Options of the main menu
    public static final int NEW_GAME = 0;
    public static final int LOAD_GAME = 1;
    public static final int GRAPHICS = 2;
    public static final int QUIT = 3;

    // Options of the class selection
    public static final int FIGHTER = 0;
    public static final int THIEF = 1;
    public static final int SORCERER = 2;
    public static final int BACK = 3;

    public static final int MAIN_MENU = 0;
    public static final int CLASS_SELECTION = 1;

    public TitleInput(GameContext game) {
        super(game);
    }

    @Override
    public void handle(GameAction action) {
        if (game.ui.titleScreenState == MAIN_MENU) {
            mainMenu(action);
        } else {
            classSelection(action);
        }
    }

    private void mainMenu(GameAction action) {
        moveMenuCursor(action, QUIT, false);

        if (action == GameAction.CONFIRM) {
            switch (game.ui.selectedOption) {
                case NEW_GAME:
                    startGame();
                    break;
                case LOAD_GAME:
                    // Not implemented yet
                    break;
                case GRAPHICS:
                    GraphicsInput.open(game.ui, GameState.TITLE);
                    break;
                case QUIT:
                    System.exit(0);
                    break;
            }
        }
    }

    // Class selection screen (Fighter / Thief / Sorcerer / Back).
    // Note: nothing sets titleScreenState to 1 at the moment, so this screen
    // is not reachable yet; it is kept from the tutorial.
    private void classSelection(GameAction action) {
        moveMenuCursor(action, BACK, false);

        if (action == GameAction.CONFIRM) {
            if (game.ui.selectedOption == BACK) {
                game.ui.titleScreenState = MAIN_MENU;
            } else {
                startGame();
            }
        }
    }

    private void startGame() {
        game.ui.gameState = GameState.PLAY;
        game.audio.playMusic(SoundId.MAIN_THEME);
    }
}
