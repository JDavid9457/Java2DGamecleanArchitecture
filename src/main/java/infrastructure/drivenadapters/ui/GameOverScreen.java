package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;

import domain.usecase.view.gateway.ScreenView;
import domain.model.text.GameText;
import domain.usecase.input.GameOverInputUseCase;

/** Darkens the game and offers Retry / Quit. */
public class GameOverScreen implements Screen {

    private static final Color DIM = new Color(0, 0, 0, 150);
    private static final MenuCursor CURSOR = new MenuCursor(40);
    private static final float TITLE_FONT_SIZE = 110f;
    private static final float OPTION_FONT_SIZE = 50f;
    private static final int SHADOW_OFFSET = 4;
    private static final int OPTION_SPACING = 55;
    // Vertical positions, in tiles
    private static final int TITLE_ROW = 4;
    private static final int OPTIONS_GAP = 4;

    private final ScreenView game;

    public GameOverScreen(ScreenView game) {
        this.game = game;
    }

    @Override
    public void draw(Graphics2D g2) {
        g2.setColor(DIM);
        g2.fillRect(0, 0, game.dimensions().screenWidth(), game.dimensions().screenHeight());

        // "Game Over" in white over a black shadow
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, TITLE_FONT_SIZE));
        int x = UiDraw.centeredX(g2, GameText.GAME_OVER.text(), game.dimensions().screenWidth());
        int y = game.dimensions().tileSize() * TITLE_ROW;
        g2.setColor(Color.black);
        g2.drawString(GameText.GAME_OVER.text(), x, y);
        g2.setColor(Color.white);
        g2.drawString(GameText.GAME_OVER.text(), x - SHADOW_OFFSET, y - SHADOW_OFFSET);

        g2.setFont(g2.getFont().deriveFont(OPTION_FONT_SIZE));
        y += game.dimensions().tileSize() * OPTIONS_GAP;
        drawCenteredOption(g2, GameText.RETRY.text(), y, GameOverInputUseCase.RETRY);
        y += OPTION_SPACING;
        drawCenteredOption(g2, GameText.QUIT.text(), y, GameOverInputUseCase.QUIT);
    }

    private void drawCenteredOption(Graphics2D g2, String text, int y, int optionIndex) {
        int x = UiDraw.centeredX(g2, text, game.dimensions().screenWidth());
        CURSOR.option(g2, text, new Point(x, y), game.ui().selectedOption == optionIndex);
    }
}
