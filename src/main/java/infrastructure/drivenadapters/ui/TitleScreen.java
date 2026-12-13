package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;

import domain.usecase.GameContext;
import domain.usecase.input.TitleInput;
import domain.usecase.text.GameText;
import infrastructure.drivenadapters.render.SpriteRepository;

/** Title screen: game name, the hero and the main menu. */
public class TitleScreen implements Screen {

    private static final float TITLE_FONT_SIZE = 96f;
    private static final float MENU_FONT_SIZE = 48f;
    private static final float CLASS_FONT_SIZE = 42f;
    private static final int SHADOW_OFFSET = 5;
    // Vertical positions, in tiles
    private static final int TITLE_ROW = 3;
    private static final int HERO_GAP = 2;
    private static final double MENU_GAP = 3.0;
    private static final int CLASS_LIST_GAP = 3;
    private static final int BACK_GAP = 2;
    // The hero is drawn at double size
    private static final int HERO_SCALE = 2;

    private final GameContext game;
    private final SpriteRepository sprites;
    private final MenuCursor cursor;

    public TitleScreen(GameContext game, SpriteRepository sprites) {
        this.game = game;
        this.sprites = sprites;
        this.cursor = new MenuCursor(game.dimensions.tileSize());
    }

    @Override
    public void draw(Graphics2D g2) {
        if (game.ui.titleScreenState == TitleInput.MAIN_MENU) {
            drawMainMenu(g2);
        } else {
            drawClassSelection(g2);
        }
    }

    private void drawMainMenu(Graphics2D g2) {
        int tile = game.dimensions.tileSize();
        g2.setColor(Color.black);
        g2.fillRect(0, 0, game.dimensions.screenWidth(), game.dimensions.screenHeight());

        int y = tile * TITLE_ROW;
        drawTitle(g2, y);

        int heroSize = tile * HERO_SCALE;
        y += tile * HERO_GAP;
        g2.drawImage(sprites.image(game.player().down1), (game.dimensions.screenWidth() - heroSize) / 2, y, heroSize, heroSize, null);

        g2.setFont(g2.getFont().deriveFont(Font.BOLD, MENU_FONT_SIZE));
        y += (int) (tile * MENU_GAP);
        drawCenteredOption(g2, GameText.NEW_GAME, y, TitleInput.NEW_GAME);
        y += tile;
        drawLoadOption(g2, y);
        y += tile;
        drawCenteredOption(g2, GameText.TITLE_OPTIONS, y, TitleInput.OPTIONS);
        y += tile;
        drawCenteredOption(g2, GameText.TITLE_QUIT, y, TitleInput.QUIT);
    }

    // Game name in white over a gray shadow
    private void drawTitle(Graphics2D g2, int y) {
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, TITLE_FONT_SIZE));
        int x = UiDraw.centeredX(g2, GameText.GAME_TITLE, game.dimensions.screenWidth());
        g2.setColor(Color.gray);
        g2.drawString(GameText.GAME_TITLE, x + SHADOW_OFFSET, y + SHADOW_OFFSET);
        g2.setColor(Color.white);
        g2.drawString(GameText.GAME_TITLE, x, y);
    }

    // Not reachable yet: nothing sets titleScreenState to CLASS_SELECTION (kept from the tutorial)
    private void drawClassSelection(Graphics2D g2) {
        int tile = game.dimensions.tileSize();
        g2.setColor(Color.white);
        g2.setFont(g2.getFont().deriveFont(CLASS_FONT_SIZE));

        int y = tile * TITLE_ROW;
        g2.drawString(GameText.SELECT_CLASS, UiDraw.centeredX(g2, GameText.SELECT_CLASS, game.dimensions.screenWidth()), y);

        y += tile * CLASS_LIST_GAP;
        drawCenteredOption(g2, GameText.FIGHTER, y, TitleInput.FIGHTER);
        y += tile;
        drawCenteredOption(g2, GameText.THIEF, y, TitleInput.THIEF);
        y += tile;
        drawCenteredOption(g2, GameText.SORCERER, y, TitleInput.SORCERER);
        y += tile * BACK_GAP;
        drawCenteredOption(g2, GameText.BACK, y, TitleInput.BACK);
    }

    // Without saved games there is nothing to load: shown in gray, the cursor skips it
    private void drawLoadOption(Graphics2D g2, int y) {
        if (game.saves().anySaved()) {
            drawCenteredOption(g2, GameText.LOAD_GAME, y, TitleInput.LOAD_GAME);
        } else {
            g2.setColor(Color.gray);
            g2.drawString(GameText.LOAD_GAME, UiDraw.centeredX(g2, GameText.LOAD_GAME, game.dimensions.screenWidth()), y);
            g2.setColor(Color.white);
        }
    }

    // Also remembers where the option is, so the mouse can point at it (cursor included)
    private void drawCenteredOption(Graphics2D g2, String text, int y, int optionIndex) {
        Point at = new Point(UiDraw.centeredX(g2, text, game.dimensions.screenWidth()), y);
        cursor.option(g2, text, at, game.ui.selectedOption == optionIndex);
        game.ui.addOptionArea(optionIndex, UiDraw.textArea(g2, text, at, game.dimensions.tileSize()));
    }
}
