package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

import domain.model.text.GameText;
import domain.usecase.view.gateway.ScreenView;

/** "PAUSED" in the middle of the screen, over the life, mana, clock, weapon and money. */
public class PauseScreen implements Screen {

    private static final float FONT_SIZE = 80f;

    private final ScreenView game;
    private final PlayerStatusHud hud;
    private final TopRightHud corner;

    public PauseScreen(ScreenView game, PlayerStatusHud hud, TopRightHud corner) {
        this.game = game;
        this.hud = hud;
        this.corner = corner;
    }

    @Override
    public void draw(Graphics2D g2) {
        hud.draw(g2);
        corner.draw(g2);
        // The money above leaves its green behind
        g2.setColor(Color.white);
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, FONT_SIZE));
        int x = UiDraw.centeredX(g2, GameText.PAUSED.text(), game.dimensions().screenWidth());
        g2.drawString(GameText.PAUSED.text(), x, game.dimensions().screenHeight() / 2);
    }
}
