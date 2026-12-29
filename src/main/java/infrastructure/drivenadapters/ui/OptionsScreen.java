package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.List;

import domain.usecase.input.OptionsInput;
import domain.usecase.text.GameText;
import domain.usecase.view.ScreenView;

/** Options window and its sub-pages (controls, end game). Graphics and Sound have their own screens. */
public class OptionsScreen implements Screen {

    private static final int CURSOR_OFFSET = 25;
    private static final MenuCursor CURSOR = new MenuCursor(CURSOR_OFFSET);
    private static final float FONT_SIZE = 32f;
    private static final int LINE_HEIGHT = 40;
    // Window position and size, in tiles (the same as the Graphics and Sound pages)
    private static final int FRAME_COL = 5;
    private static final int FRAME_WIDTH = 10;
    private static final int FRAME_HEIGHT = 10;
    // Rows inside the window, in tiles from its top
    private static final int FIRST_OPTION_ROW = 3;
    private static final int BOTTOM_BACK_ROW = 9;
    private static final int CONTROLS_FIRST_ROW = 2;
    // The controls are closer together than a tile, so that all of them fit above Back
    private static final int CONTROLS_LINE_HEIGHT = 28;
    private static final int CONFIRMATION_GAP = 3;
    // Columns inside the window, in tiles from its left
    private static final int KEY_COL = 7;

    private final ScreenView game;

    public OptionsScreen(ScreenView game) {
        this.game = game;
    }

    @Override
    public void draw(Graphics2D g2) {
        int tile = game.dimensions().tileSize();
        g2.setColor(Color.white);
        g2.setFont(g2.getFont().deriveFont(FONT_SIZE));

        Point frame = new Point(tile * FRAME_COL, tile);
        UiDraw.subWindow(g2, new Rectangle(frame.x, frame.y, tile * FRAME_WIDTH, tile * FRAME_HEIGHT));

        switch (game.ui().subState) {
            case OptionsInput.TOP_MENU -> drawTopMenu(g2, frame);
            case OptionsInput.CONTROLS -> drawControls(g2, frame);
            case OptionsInput.END_GAME_CONFIRMATION -> drawEndGameConfirmation(g2, frame);
            default -> {
                // No other pages
            }
        }
    }

    private void drawTopMenu(Graphics2D g2, Point frame) {
        int tile = game.dimensions().tileSize();
        drawTitle(g2, GameText.OPTIONS, frame);

        int x = frame.x + tile;
        int y = frame.y + tile * FIRST_OPTION_ROW;
        option(g2, GameText.GRAPHICS, new Point(x, y), OptionsInput.GRAPHICS_ROW);
        option(g2, GameText.SOUND, new Point(x, y + tile * OptionsInput.SOUND_ROW), OptionsInput.SOUND_ROW);
        option(g2, GameText.CONTROL, new Point(x, y + tile * OptionsInput.CONTROLS_ROW), OptionsInput.CONTROLS_ROW);
        drawEndGameOption(g2, new Point(x, y + tile * OptionsInput.END_GAME_ROW));
        // "Back" at the bottom, in the same place as on the other pages
        option(g2, GameText.BACK, new Point(x, frame.y + tile * BOTTOM_BACK_ROW), OptionsInput.BACK_ROW);
    }

    // On the title screen there is no game to end: shown in gray, the cursor skips it
    private void drawEndGameOption(Graphics2D g2, Point at) {
        if (game.ui().optionsOverTitle()) {
            g2.setColor(Color.gray);
            g2.drawString(GameText.END_GAME, at.x, at.y);
            g2.setColor(Color.white);
        } else {
            option(g2, GameText.END_GAME, at, OptionsInput.END_GAME_ROW);
        }
    }

    private void drawControls(Graphics2D g2, Point frame) {
        int tile = game.dimensions().tileSize();
        drawTitle(g2, GameText.CONTROL, frame);

        int labelX = frame.x + tile;
        int keyX = frame.x + tile * KEY_COL;
        int y = frame.y + tile * CONTROLS_FIRST_ROW;
        for (List<String> control : GameText.CONTROLS) {
            g2.drawString(control.get(0), labelX, y);
            g2.drawString(control.get(1), keyX, y);
            y += CONTROLS_LINE_HEIGHT;
        }

        option(g2, GameText.BACK, new Point(labelX, frame.y + tile * BOTTOM_BACK_ROW), 0);
    }

    private void drawEndGameConfirmation(Graphics2D g2, Point frame) {
        int tile = game.dimensions().tileSize();
        int y = UiDraw.lines(g2, GameText.END_GAME_QUESTION,
                new Point(frame.x + tile, frame.y + tile * FIRST_OPTION_ROW), LINE_HEIGHT);

        y += tile * CONFIRMATION_GAP;
        drawCenteredOption(g2, GameText.YES, y, OptionsInput.YES);
        y += tile;
        drawCenteredOption(g2, GameText.NO, y, OptionsInput.NO);
    }

    private void drawCenteredOption(Graphics2D g2, String text, int y, int optionIndex) {
        option(g2, text, new Point(UiDraw.centeredX(g2, text, game.dimensions().screenWidth()), y), optionIndex);
    }

    private void drawTitle(Graphics2D g2, String title, Point frame) {
        g2.drawString(title, UiDraw.centeredX(g2, title, game.dimensions().screenWidth()), frame.y + game.dimensions().tileSize());
    }

    // Also remembers where the option is, so the mouse can point at it (cursor included)
    private void option(Graphics2D g2, String text, Point at, int optionIndex) {
        CURSOR.option(g2, text, at, game.ui().selectedOption == optionIndex);
        game.ui().addOptionArea(optionIndex, UiDraw.textArea(g2, text, at, CURSOR_OFFSET));
    }
}
