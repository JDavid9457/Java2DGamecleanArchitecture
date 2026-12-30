package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;

import domain.usecase.view.gateway.ScreenView;
import domain.model.text.GameText;
import domain.usecase.input.OptionsInputUseCase;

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
    private static final int CONTROLS_LINE_HEIGHT = 26;
    private static final int CONFIRMATION_GAP = 3;
    // Columns inside the window, in tiles from its left
    private static final int KEY_COL = 7;
    private static final int LANGUAGE_COL = 4;
    // Between what a key does and the key, in its text
    private static final String KEY_MARK = " \\| ";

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
            case OptionsInputUseCase.TOP_MENU -> drawTopMenu(g2, frame);
            case OptionsInputUseCase.CONTROLS -> drawControls(g2, frame);
            case OptionsInputUseCase.END_GAME_CONFIRMATION -> drawEndGameConfirmation(g2, frame);
            default -> {
                // No other pages
            }
        }
    }

    private void drawTopMenu(Graphics2D g2, Point frame) {
        int tile = game.dimensions().tileSize();
        drawTitle(g2, GameText.OPTIONS.text(), frame);

        int x = frame.x + tile;
        int y = frame.y + tile * FIRST_OPTION_ROW;
        option(g2, GameText.GRAPHICS.text(), new Point(x, y), OptionsInputUseCase.GRAPHICS_ROW);
        option(g2, GameText.SOUND.text(), new Point(x, y + tile * OptionsInputUseCase.SOUND_ROW),
                OptionsInputUseCase.SOUND_ROW);
        drawLanguage(g2, new Point(x, y + tile * OptionsInputUseCase.LANGUAGE_ROW));
        option(g2, GameText.CONTROL.text(), new Point(x, y + tile * OptionsInputUseCase.CONTROLS_ROW),
                OptionsInputUseCase.CONTROLS_ROW);
        drawEndGameOption(g2, new Point(x, y + tile * OptionsInputUseCase.END_GAME_ROW));
        // "Back" at the bottom, in the same place as on the other pages
        option(g2, GameText.BACK.text(), new Point(x, frame.y + tile * BOTTOM_BACK_ROW), OptionsInputUseCase.BACK_ROW);
    }

    // Each language is called by its own name
    private void drawLanguage(Graphics2D g2, Point at) {
        option(g2, GameText.LANGUAGE.text(), at, OptionsInputUseCase.LANGUAGE_ROW);
        String value = GameText.LANGUAGE_VALUE.formatted(game.settings().language().displayName());
        Point valueAt = new Point(at.x + game.dimensions().tileSize() * LANGUAGE_COL, at.y);
        new StepArrows(value, OptionsInputUseCase.LANGUAGE_ROW).draw(g2, valueAt, game.ui());
    }

    // On the title screen there is no game to end: shown in gray, the cursor skips it
    private void drawEndGameOption(Graphics2D g2, Point at) {
        if (game.ui().optionsOverTitle()) {
            g2.setColor(Color.gray);
            g2.drawString(GameText.END_GAME.text(), at.x, at.y);
            g2.setColor(Color.white);
        } else {
            option(g2, GameText.END_GAME.text(), at, OptionsInputUseCase.END_GAME_ROW);
        }
    }

    private void drawControls(Graphics2D g2, Point frame) {
        int tile = game.dimensions().tileSize();
        drawTitle(g2, GameText.CONTROL.text(), frame);

        int labelX = frame.x + tile;
        int keyX = frame.x + tile * KEY_COL;
        int y = frame.y + tile * CONTROLS_FIRST_ROW;
        for (String control : GameText.CONTROLS.lines()) {
            String[] parts = control.split(KEY_MARK);
            g2.drawString(parts[0], labelX, y);
            g2.drawString(parts[1], keyX, y);
            y += CONTROLS_LINE_HEIGHT;
        }

        option(g2, GameText.BACK.text(), new Point(labelX, frame.y + tile * BOTTOM_BACK_ROW), 0);
    }

    private void drawEndGameConfirmation(Graphics2D g2, Point frame) {
        int tile = game.dimensions().tileSize();
        int y = UiDraw.lines(g2, GameText.END_GAME_QUESTION.text(),
                new Point(frame.x + tile, frame.y + tile * FIRST_OPTION_ROW), LINE_HEIGHT);

        y += tile * CONFIRMATION_GAP;
        drawCenteredOption(g2, GameText.YES.text(), y, OptionsInputUseCase.YES);
        y += tile;
        drawCenteredOption(g2, GameText.NO.text(), y, OptionsInputUseCase.NO);
    }

    private void drawCenteredOption(Graphics2D g2, String text, int y, int optionIndex) {
        option(g2, text, new Point(UiDraw.centeredX(g2, text, game.dimensions().screenWidth()), y), optionIndex);
    }

    private void drawTitle(Graphics2D g2, String title, Point frame) {
        g2.drawString(title, UiDraw.centeredX(g2, title, game.dimensions().screenWidth()), frame.y + game.dimensions()
                .tileSize());
    }

    // Also remembers where the option is, so the mouse can point at it (cursor included)
    private void option(Graphics2D g2, String text, Point at, int optionIndex) {
        CURSOR.option(g2, text, at, game.ui().selectedOption == optionIndex);
        game.ui().addOptionArea(optionIndex, UiDraw.textArea(g2, text, at, CURSOR_OFFSET));
    }
}
