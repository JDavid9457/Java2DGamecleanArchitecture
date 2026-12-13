package domain.usecase.input;

import domain.model.game.GameAction;
import domain.model.game.GameMap;
import domain.usecase.GameContext;
import domain.usecase.GameState;

/**
 * Normal gameplay. Walking (W/A/S/D) and shooting (F) are not handled here:
 * Player.update() checks every frame whether those keys are held down.
 */
public class PlayInput extends StateInput {

    private static final int MINUTES_PER_DEBUG_JUMP = 60;

    // A debug shower lasts a minute

    // The test shower (key Y) lasts 3 minutes, like a short natural one
    private static final int DEBUG_RAIN_FRAMES = 3 * 60 * 60;

    public PlayInput(GameContext game) {
        super(game);
    }

    @Override
    public void handle(GameAction action) {
        switch (action) {
            case PAUSE:
                game.ui.changeState(GameState.PAUSE);
                break;
            case CHARACTER:
                game.ui.changeState(GameState.CHARACTER);
                break;
            case MENU:
                OptionsInput.open(game.ui, GameState.PLAY);
                break;
            case CONFIRM:
                // Talk, attack or interact; consumed by Player/EventHandler
                game.player().enterPressed = true;
                break;
            case RELOAD_MAP:
                reloadCurrentMap();
                break;
            case ADVANCE_TIME:
                // Debug helper: see the whole day without waiting 24 minutes
                game.clock().advance(MINUTES_PER_DEBUG_JUMP);
                break;
            case TOGGLE_RAIN:
                toggleRain();
                break;
            default:
                break;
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

    // Debug helper: re-read the map file so map edits show up without restarting
    private void reloadCurrentMap() {
        game.loadMap(GameMap.byIndex(game.world.currentMap()));
    }
}
