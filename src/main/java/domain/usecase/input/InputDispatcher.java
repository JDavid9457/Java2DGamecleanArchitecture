package domain.usecase.input;

import java.util.EnumMap;
import java.util.Map;

import domain.contracts.GameControls;
import domain.model.game.GameAction;
import domain.model.game.GameState;
import domain.model.game.PointerEvent;
import domain.usecase.trade.TradeUseCase;

/**
 * Runs on the game thread at the start of every frame: takes the key
 * presses and mouse events recorded since the last frame and sends each
 * one to the handler of the current game state.
 */
public class InputDispatcher {

    private final GameControls game;
    private final Map<GameState, StateInput> handlers = new EnumMap<>(GameState.class);

    public InputDispatcher(GameControls game) {
        this.game = game;

        MenuDesk desk = new MenuDesk(game.ui(), game.audio());
        handlers.put(GameState.TITLE, new TitleInput(desk, game));
        handlers.put(GameState.PLAY, new PlayInput(desk, game));
        handlers.put(GameState.PAUSE, new PauseInput(desk));
        handlers.put(GameState.DIALOGUE, new DialogueInput(desk));
        handlers.put(GameState.CHARACTER, new CharacterInput(desk, game.player(), game.events()));
        handlers.put(GameState.MAP, new MapInput(desk));
        handlers.put(GameState.OPTIONS, new OptionsInput(desk, game.settings()));
        handlers.put(GameState.GRAPHICS, new GraphicsInput(desk, game.settings()));
        handlers.put(GameState.SOUND, new SoundInput(desk, game.settings()));
        handlers.put(GameState.GAME_OVER, new GameOverInput(desk, game));
        handlers.put(GameState.TRADE, new TradeInput(desk, game.player(), new TradeUseCase(game.tradeRules()), game.events()));
        handlers.put(GameState.SAVE, new SaveInput(desk, game.saves(), game.events()));
        handlers.put(GameState.SLOTS, new SlotsInput(desk, game));
        handlers.put(GameState.HACKING, new HackInput(desk, game.hacking()));
        handlers.put(GameState.WORKSHOP, new WorkshopInput(desk, game.workshop()));
        handlers.put(GameState.CUTSCENE, new CutsceneInput(desk, game.cutscene()));
        // TRANSITION ignores input on purpose (the screen is fading)
    }

    public void processPendingInput() {
        GameAction action;
        while ((action = game.input().pollPressed()) != null) {
            // Look the handler up for every action: an action can change the state
            StateInput handler = handlers.get(game.ui().state());
            if (handler != null) {
                handler.handle(action);
            }
        }
        PointerEvent event;
        while ((event = game.input().pollPointer()) != null) {
            StateInput handler = handlers.get(game.ui().state());
            if (handler != null) {
                handler.handlePointer(event);
            }
        }
    }
}
