package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;

import domain.usecase.view.gateway.ScreenView;
import domain.model.geometry.Direction;
import domain.model.text.GameText;
import domain.usecase.input.TitleInputUseCase;
import infrastructure.drivenadapters.render.Figure;

/** Title screen: game name, the hero and the main menu. */
public class TitleScreen implements Screen {

    private static final float TITLE_FONT_SIZE = 96f;
    private static final float MENU_FONT_SIZE = 48f;
    private static final int SHADOW_OFFSET = 5;
    // Vertical positions, in tiles
    private static final int TITLE_ROW = 3;
    private static final int HERO_GAP = 2;
    private static final double MENU_GAP = 3.0;
    // The hero is drawn at double size
    private static final int HERO_SCALE = 2;

    private final ScreenView game;
    private final Figure hero;
    private final MenuCursor cursor;

    public TitleScreen(ScreenView game) {
        this.game = game;
        this.hero = new Figure(game.dimensions().tileSize());
        this.cursor = new MenuCursor(game.dimensions().tileSize());
    }

    @Override
    public void draw(Graphics2D g2) {
        int tile = game.dimensions().tileSize();
        g2.setColor(Color.black);
        g2.fillRect(0, 0, game.dimensions().screenWidth(), game.dimensions().screenHeight());

        int y = tile * TITLE_ROW;
        drawTitle(g2, y);

        int heroSize = hero.size() * HERO_SCALE;
        y += tile * HERO_GAP;
        // The feet stay in their place: the head goes up
        g2.drawImage(hero.image(game.player().walkSprites().frame(Direction.DOWN, true)),
                (game.dimensions().screenWidth() - heroSize) / 2, y + tile * HERO_SCALE - heroSize, heroSize, heroSize,
                null);

        g2.setFont(g2.getFont().deriveFont(Font.BOLD, MENU_FONT_SIZE));
        y += (int) (tile * MENU_GAP);
        drawCenteredOption(g2, GameText.NEW_GAME.text(), y, TitleInputUseCase.NEW_GAME);
        y += tile;
        drawLoadOption(g2, y);
        y += tile;
        drawCenteredOption(g2, GameText.TITLE_OPTIONS.text(), y, TitleInputUseCase.OPTIONS);
        y += tile;
        drawCenteredOption(g2, GameText.TITLE_QUIT.text(), y, TitleInputUseCase.QUIT);
    }

    // Game name in white over a gray shadow
    private void drawTitle(Graphics2D g2, int y) {
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, TITLE_FONT_SIZE));
        int x = UiDraw.centeredX(g2, GameText.GAME_TITLE.text(), game.dimensions().screenWidth());
        g2.setColor(Color.gray);
        g2.drawString(GameText.GAME_TITLE.text(), x + SHADOW_OFFSET, y + SHADOW_OFFSET);
        g2.setColor(Color.white);
        g2.drawString(GameText.GAME_TITLE.text(), x, y);
    }

    // Without saved games there is nothing to load: shown in gray, the cursor skips it
    private void drawLoadOption(Graphics2D g2, int y) {
        if (game.saves().anySaved()) {
            drawCenteredOption(g2, GameText.LOAD_GAME.text(), y, TitleInputUseCase.LOAD_GAME);
        } else {
            g2.setColor(Color.gray);
            g2.drawString(GameText.LOAD_GAME.text(), UiDraw.centeredX(g2, GameText.LOAD_GAME.text(), game.dimensions()
                    .screenWidth()), y);
            g2.setColor(Color.white);
        }
    }

    // Also remembers where the option is, so the mouse can point at it (cursor included)
    private void drawCenteredOption(Graphics2D g2, String text, int y, int optionIndex) {
        Point at = new Point(UiDraw.centeredX(g2, text, game.dimensions().screenWidth()), y);
        cursor.option(g2, text, at, game.ui().selectedOption == optionIndex);
        game.ui().addOptionArea(optionIndex, UiDraw.textArea(g2, text, at, game.dimensions().tileSize()));
    }
}
