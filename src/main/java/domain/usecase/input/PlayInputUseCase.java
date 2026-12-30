package domain.usecase.input;

import java.util.Objects;

import domain.usecase.input.gateway.PlayControls;
import domain.model.game.GameAction;
import domain.model.game.GameState;

/**
 * Normal gameplay. Walking (W/A/S/D) and shooting (F) are not handled here:
 * PlayerUseCase.update() checks every frame whether those keys are held down.
 */
public class PlayInputUseCase extends StateInputUseCase {

    private static final int MINUTES_PER_DEBUG_JUMP = 60;

    // A debug shower lasts a minute

    // The test shower (key Y) lasts 3 minutes, like a short natural one
    private static final int DEBUG_RAIN_FRAMES = 3 * 60 * 60;

    private final PlayControls game;

    public PlayInputUseCase(MenuDeskUseCase desk, PlayControls game) {
        super(desk);
        this.game = Objects.requireNonNull(game, "game");
    }

    @Override
    public void handle(GameAction action) {
        switch (action) {
            case PAUSE -> ui.changeState(GameState.PAUSE);
            case CHARACTER -> ui.changeState(GameState.CHARACTER);
            case MAP -> ui.changeState(GameState.MAP);
            case MENU -> OptionsInputUseCase.open(ui, GameState.PLAY);
            // Talk, attack or interact; consumed by Player/EventHandlerUseCase
            case CONFIRM -> game.player().pressEnter();
            case HACK -> takeOutPhone();
            case CHANGE_ROUNDS -> game.player().belongings().changeRounds();
            case RELOAD_MAP -> game.reloadMap();
            // Debug helper: see the whole day without waiting 24 minutes
            case ADVANCE_TIME -> game.clock().advance(MINUTES_PER_DEBUG_JUMP);
            case TOGGLE_RAIN -> toggleRain();
            default -> {
                // Walking and shooting: see PlayerUseCase.update()
            }
        }
    }

    private void takeOutPhone() {
        if (!game.player().isDriving() && game.hacking().start()) {
            ui.selectedOption = 0;
            ui.changeState(GameState.HACKING);
        }
    }

    // Debug helper: see the rain without waiting for it
    private void toggleRain() {
        if (game.weather().isRaining()) {
            game.weather().stopRain();
        } else {
            game.weather().startRain(DEBUG_RAIN_FRAMES);
        }
    }
}
