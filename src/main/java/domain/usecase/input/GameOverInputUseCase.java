package domain.usecase.input;

import java.util.Objects;

import domain.usecase.input.gateway.GameSession;
import domain.model.game.GameAction;
import domain.model.game.GameState;
import domain.model.game.SoundId;

/**
 * Game over screen: Retry / Quit (back to title). They only answer once they
 * are seen: whoever was pressing keys in the fight does not skip the scene.
 */
public class GameOverInputUseCase extends StateInputUseCase {

    public static final int RETRY = 0;
    public static final int QUIT = 1;
    /** Frames from the death until the options appear. */
    public static final int OPTIONS_AFTER_FRAMES = 130;

    private final GameSession game;

    public GameOverInputUseCase(MenuDeskUseCase desk, GameSession game) {
        super(desk);
        this.game = Objects.requireNonNull(game, "game");
    }

    @Override
    public void handle(GameAction action) {
        if (ui.framesOnThisScreen() < OPTIONS_AFTER_FRAMES) {
            return;
        }
        moveMenuCursor(action, QUIT, true);

        if (action == GameAction.CONFIRM) {
            if (ui.selectedOption == RETRY) {
                ui.changeState(GameState.PLAY);
                game.retry();
                audio.playMusic(SoundId.MAIN_THEME);
            } else if (ui.selectedOption == QUIT) {
                ui.changeState(GameState.TITLE);
                game.restart();
            }
        }
    }
}
