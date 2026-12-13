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
            default:
                break;
        }
    }

    // Debug helper: re-read the map file so map edits show up without restarting
    private void reloadCurrentMap() {
        game.loadMap(GameMap.byIndex(game.world.currentMap()));
    }
}
