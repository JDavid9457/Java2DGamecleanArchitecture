package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Graphics2D;

import domain.usecase.GameContext;

/**
 * Fade to black when teleporting between maps. Only draws: the fade
 * progress and the map change are handled by EventHandler.updateTransition().
 */
public class TransitionScreen implements Screen {

    private final GameContext game;

    public TransitionScreen(GameContext game) {
        this.game = game;
    }

    @Override
    public void draw(Graphics2D g2) {
        g2.setColor(new Color(0, 0, 0, game.eventHandler().getTransitionAlpha()));
        g2.fillRect(0, 0, game.dimensions.screenWidth(), game.dimensions.screenHeight());
    }
}
