package infrastructure.drivenadapters.ui;

import java.awt.Font;
import java.awt.Graphics2D;

import domain.usecase.GameContext;
import domain.usecase.text.GameText;

/** "PAUSED" in the middle of the screen, over the life and mana. */
public class PauseScreen implements Screen {

    private static final float FONT_SIZE = 80f;

    private final GameContext game;
    private final PlayerStatusHud hud;

    public PauseScreen(GameContext game, PlayerStatusHud hud) {
        this.game = game;
        this.hud = hud;
    }

    @Override
    public void draw(Graphics2D g2) {
        hud.draw(g2);
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, FONT_SIZE));
        int x = UiDraw.centeredX(g2, GameText.PAUSED, game.dimensions.screenWidth());
        g2.drawString(GameText.PAUSED, x, game.dimensions.screenHeight() / 2);
    }
}
