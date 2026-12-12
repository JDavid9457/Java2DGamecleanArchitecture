package infrastructure.drivenadapters.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.List;

import domain.model.game.Volume;
import domain.usecase.GameContext;
import domain.usecase.input.OptionsInput;
import domain.usecase.text.GameText;

/** Options window and its sub-pages (controls, end game). Graphics has its own screen. */
public class OptionsScreen implements Screen {

    private static final MenuCursor CURSOR = new MenuCursor(25);
    private static final float FONT_SIZE = 32f;
    private static final int LINE_HEIGHT = 40;
    private static final int BOX_SIZE = 24;
    // The bar keeps the width of five boxes, whatever the number of volume steps
    private static final int BAR_WIDTH = BOX_SIZE * 5;
    private static final int BOX_STROKE = 3;
    // Window position and size, in tiles
    private static final int FRAME_COL = 6;
    private static final int FRAME_WIDTH = 8;
    private static final int FRAME_HEIGHT = 10;
    // Rows inside the window, in tiles from its top
    private static final int FIRST_OPTION_ROW = 3;
    private static final int BACK_GAP = 2;
    private static final int BOTTOM_BACK_ROW = 9;
    private static final int CONTROLS_FIRST_ROW = 2;
    private static final int CONFIRMATION_GAP = 3;
    private static final int SETTING_BOXES_ROW = 2;
    // Columns inside the window, in tiles from its left
    private static final double VALUE_COL = 4.5;
    private static final int KEY_COL = 6;

    private final GameContext game;

    public OptionsScreen(GameContext game) {
        this.game = game;
    }

    @Override
    public void draw(Graphics2D g2) {
        int tile = game.dimensions.tileSize();
        g2.setColor(Color.white);
        g2.setFont(g2.getFont().deriveFont(FONT_SIZE));

        Point frame = new Point(tile * FRAME_COL, tile);
        UiDraw.subWindow(g2, new Rectangle(frame.x, frame.y, tile * FRAME_WIDTH, tile * FRAME_HEIGHT));

        switch (game.ui.subState) {
            case OptionsInput.TOP_MENU -> drawTopMenu(g2, frame);
            case OptionsInput.CONTROLS -> drawControls(g2, frame);
            case OptionsInput.END_GAME_CONFIRMATION -> drawEndGameConfirmation(g2, frame);
            default -> {
                // No other pages
            }
        }
    }

    private void drawTopMenu(Graphics2D g2, Point frame) {
        int tile = game.dimensions.tileSize();
        drawTitle(g2, GameText.OPTIONS, frame);

        int x = frame.x + tile;
        int y = frame.y + tile * FIRST_OPTION_ROW;
        option(g2, GameText.GRAPHICS, new Point(x, y), OptionsInput.GRAPHICS_ROW);
        option(g2, GameText.MUSIC, new Point(x, y + tile * OptionsInput.MUSIC_ROW), OptionsInput.MUSIC_ROW);
        option(g2, GameText.SOUND_EFFECTS, new Point(x, y + tile * OptionsInput.SOUND_EFFECT_ROW),
                OptionsInput.SOUND_EFFECT_ROW);
        option(g2, GameText.CONTROL, new Point(x, y + tile * OptionsInput.CONTROLS_ROW), OptionsInput.CONTROLS_ROW);
        drawEndGameOption(g2, new Point(x, y + tile * OptionsInput.END_GAME_ROW));
        // "Back" is separated from the rest by an empty row
        int backY = y + tile * (OptionsInput.END_GAME_ROW + BACK_GAP);
        option(g2, GameText.BACK, new Point(x, backY), OptionsInput.BACK_ROW);

        drawSettingValues(g2, frame);
    }

    // On the title screen there is no game to end: shown in gray, the cursor skips it
    private void drawEndGameOption(Graphics2D g2, Point at) {
        if (game.ui.optionsOverTitle()) {
            g2.setColor(Color.gray);
            g2.drawString(GameText.END_GAME, at.x, at.y);
            g2.setColor(Color.white);
        } else {
            option(g2, GameText.END_GAME, at, OptionsInput.END_GAME_ROW);
        }
    }

    // The two volume bars, to the right of their names
    private void drawSettingValues(Graphics2D g2, Point frame) {
        int tile = game.dimensions.tileSize();
        int x = frame.x + (int) (tile * VALUE_COL);
        // The boxes start one box below this row
        int y = frame.y + tile * SETTING_BOXES_ROW + BOX_SIZE;
        g2.setStroke(new BasicStroke(BOX_STROKE));
        drawVolumeBar(g2, new Point(x, y + tile * OptionsInput.MUSIC_ROW), game.settings.musicVolume());
        drawVolumeBar(g2, new Point(x, y + tile * OptionsInput.SOUND_EFFECT_ROW),
                game.settings.soundEffectVolume());
    }

    // Filled from the left as far as the volume goes
    private void drawVolumeBar(Graphics2D g2, Point at, Volume volume) {
        g2.drawRect(at.x, at.y, BAR_WIDTH, BOX_SIZE);
        g2.fillRect(at.x, at.y, BAR_WIDTH * volume.level() / Volume.MAX, BOX_SIZE);
    }

    private void drawControls(Graphics2D g2, Point frame) {
        int tile = game.dimensions.tileSize();
        drawTitle(g2, GameText.CONTROL, frame);

        int labelX = frame.x + tile;
        int keyX = frame.x + tile * KEY_COL;
        int y = frame.y + tile * CONTROLS_FIRST_ROW;
        for (List<String> control : GameText.CONTROLS) {
            g2.drawString(control.get(0), labelX, y);
            g2.drawString(control.get(1), keyX, y);
            y += tile;
        }

        option(g2, GameText.BACK, new Point(labelX, frame.y + tile * BOTTOM_BACK_ROW), 0);
    }

    private void drawEndGameConfirmation(Graphics2D g2, Point frame) {
        int tile = game.dimensions.tileSize();
        int y = UiDraw.lines(g2, GameText.END_GAME_QUESTION,
                new Point(frame.x + tile, frame.y + tile * FIRST_OPTION_ROW), LINE_HEIGHT);

        y += tile * CONFIRMATION_GAP;
        drawCenteredOption(g2, GameText.YES, y, OptionsInput.YES);
        y += tile;
        drawCenteredOption(g2, GameText.NO, y, OptionsInput.NO);
    }

    private void drawCenteredOption(Graphics2D g2, String text, int y, int optionIndex) {
        option(g2, text, new Point(UiDraw.centeredX(g2, text, game.dimensions.screenWidth()), y), optionIndex);
    }

    private void drawTitle(Graphics2D g2, String title, Point frame) {
        g2.drawString(title, UiDraw.centeredX(g2, title, game.dimensions.screenWidth()), frame.y + game.dimensions.tileSize());
    }

    private void option(Graphics2D g2, String text, Point at, int optionIndex) {
        CURSOR.option(g2, text, at, game.ui.selectedOption == optionIndex);
    }
}
