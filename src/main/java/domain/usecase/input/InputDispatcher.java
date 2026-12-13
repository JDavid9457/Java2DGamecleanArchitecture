package domain.usecase.input;

import java.util.EnumMap;
import java.util.Map;

import domain.model.game.GameAction;
import domain.model.game.PointerEvent;
import domain.usecase.GameContext;
import domain.usecase.GameState;

/**
 * Runs on the game thread at the start of every frame: takes the key
 * presses and mouse events recorded since the last frame and sends each
 * one to the handler of the current game state.
 */
public class InputDispatcher {

    private final GameContext game;
    private final Map<GameState, StateInput> handlers = new EnumMap<>(GameState.class);

    public InputDispatcher(GameContext game) {
        this.game = game;

        handlers.put(GameState.TITLE, new TitleInput(game));
        handlers.put(GameState.PLAY, new PlayInput(game));
        handlers.put(GameState.PAUSE, new PauseInput(game));
        handlers.put(GameState.DIALOGUE, new DialogueInput(game));
        handlers.put(GameState.CHARACTER, new CharacterInput(game));
        handlers.put(GameState.OPTIONS, new OptionsInput(game));
        handlers.put(GameState.GRAPHICS, new GraphicsInput(game));
        handlers.put(GameState.SOUND, new SoundInput(game));
        handlers.put(GameState.GAME_OVER, new GameOverInput(game));
        handlers.put(GameState.TRADE, new TradeInput(game));
        handlers.put(GameState.SAVE, new SaveInput(game));
        handlers.put(GameState.SLOTS, new SlotsInput(game));
        // TRANSITION ignores input on purpose (the screen is fading)
    }

    public void processPendingInput() {
        GameAction action;
        while ((action = game.input.pollPressed()) != null) {
            // Look the handler up for every action: an action can change the state
            StateInput handler = handlers.get(game.ui.gameState);
            if (handler != null) {
                handler.handle(action);
            }
        }
        PointerEvent event;
        while ((event = game.input.pollPointer()) != null) {
            StateInput handler = handlers.get(game.ui.gameState);
            if (handler != null) {
                handler.handlePointer(event);
            }
        }
    }
}
