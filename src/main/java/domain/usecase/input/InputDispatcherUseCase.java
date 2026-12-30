package domain.usecase.input;

import java.util.EnumMap;
import java.util.Map;

import domain.usecase.input.gateway.GameControls;
import domain.model.game.GameAction;
import domain.model.game.GameState;
import domain.model.game.PointerEvent;
import domain.usecase.trade.TradeUseCase;

/**
 * Runs on the game thread at the start of every frame: takes the key
 * presses and mouse events recorded since the last frame and sends each
 * one to the handler of the current game state.
 */
public class InputDispatcherUseCase {

    private final GameControls game;
    private final Map<GameState, StateInputUseCase> handlers = new EnumMap<>(GameState.class);

    public InputDispatcherUseCase(GameControls game) {
        this.game = game;

        MenuDeskUseCase desk = new MenuDeskUseCase(game.ui(), game.audio());
        handlers.put(GameState.TITLE, new TitleInputUseCase(desk, game));
        handlers.put(GameState.PLAY, new PlayInputUseCase(desk, game));
        handlers.put(GameState.PAUSE, new PauseInputUseCase(desk));
        handlers.put(GameState.DIALOGUE, new DialogueInputUseCase(desk));
        handlers.put(GameState.CHARACTER, new CharacterInputUseCase(desk, game.player(), game.events()));
        handlers.put(GameState.MAP, new MapInputUseCase(desk));
        handlers.put(GameState.OPTIONS, new OptionsInputUseCase(desk, game.settings()));
        handlers.put(GameState.GRAPHICS, new GraphicsInputUseCase(desk, game.settings()));
        handlers.put(GameState.SOUND, new SoundInputUseCase(desk, game.settings()));
        handlers.put(GameState.GAME_OVER, new GameOverInputUseCase(desk, game));
        handlers.put(GameState.TRADE, new TradeInputUseCase(desk, game.player(), new TradeUseCase(game.tradeRules()),
                game.events()));
        handlers.put(GameState.SAVE, new SaveInputUseCase(desk, game.saves(), game.events()));
        handlers.put(GameState.SLOTS, new SlotsInputUseCase(desk, game));
        handlers.put(GameState.HACKING, new HackInputUseCase(desk, game.hacking()));
        handlers.put(GameState.WORKSHOP, new WorkshopInputUseCase(desk, game.workshop()));
        handlers.put(GameState.CUTSCENE, new CutsceneInputUseCase(desk, game.cutscene()));
        // TRANSITION ignores input on purpose (the screen is fading)
    }

    public void processPendingInput() {
        GameAction action;
        while ((action = game.input().pollPressed()) != null) {
            // Look the handler up for every action: an action can change the state
            StateInputUseCase handler = handlers.get(game.ui().state());
            if (handler != null) {
                handler.handle(action);
            }
        }
        PointerEvent event;
        while ((event = game.input().pollPointer()) != null) {
            StateInputUseCase handler = handlers.get(game.ui().state());
            if (handler != null) {
                handler.handlePointer(event);
            }
        }
    }
}
