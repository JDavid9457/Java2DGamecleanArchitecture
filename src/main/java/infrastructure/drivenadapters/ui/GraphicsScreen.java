package infrastructure.drivenadapters.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;

import domain.usecase.view.gateway.ScreenView;
import domain.model.geometry.Box;
import domain.model.text.GameText;
import domain.usecase.input.GraphicsInputUseCase;

/**
 * Graphics page: full screen check box and the window size. Drawn over the
 * world during the game; over the title, on the black the UiRenderer paints.
 */
public class GraphicsScreen implements Screen {

    private static final int CURSOR_OFFSET = 25;
    private static final MenuCursor CURSOR = new MenuCursor(CURSOR_OFFSET);
    private static final float FONT_SIZE = 32f;
    private static final int LINE_HEIGHT = 40;
    private static final int BOX_SIZE = 24;
    private static final int BOX_STROKE = 3;
    // Window position and size, in tiles (the same as the options window)
    private static final int FRAME_COL = 5;
    private static final int FRAME_WIDTH = 10;
    private static final int FRAME_HEIGHT = 10;
    // Rows inside the window, in tiles from its top
    private static final int FIRST_OPTION_ROW = 3;
    private static final int NOTE_ROW = 5;
    private static final int BACK_ROW = 9;
    // Columns inside the window, in tiles from its left
    private static final double VALUE_COL = 5.75;
    private static final int NOTE_COL = 2;

    private final ScreenView game;

    public GraphicsScreen(ScreenView game) {
        this.game = game;
    }

    @Override
    public void draw(Graphics2D g2) {
        int tile = game.dimensions().tileSize();
        g2.setColor(Color.white);
        g2.setFont(g2.getFont().deriveFont(FONT_SIZE));

        Point frame = new Point(tile * FRAME_COL, tile);
        UiDraw.subWindow(g2, new Rectangle(frame.x, frame.y, tile * FRAME_WIDTH, tile * FRAME_HEIGHT));
        g2.drawString(GameText.GRAPHICS.text(), UiDraw.centeredX(g2, GameText.GRAPHICS.text(), game.dimensions()
                .screenWidth()),
                frame.y + tile);

        int x = frame.x + tile;
        int y = frame.y + tile * FIRST_OPTION_ROW;
        option(g2, GameText.FULL_SCREEN.text(), new Point(x, y), GraphicsInputUseCase.FULL_SCREEN_ROW);
        Point checkBox = new Point(frame.x + (int) (tile * VALUE_COL), y - BOX_SIZE);
        drawCheckBox(g2, checkBox);
        game.ui().addOptionArea(GraphicsInputUseCase.FULL_SCREEN_ROW, new Box(checkBox.x, checkBox.y, BOX_SIZE,
                BOX_SIZE));
        option(g2, GameText.WINDOW_SIZE.text(), new Point(x, y + tile), GraphicsInputUseCase.WINDOW_SIZE_ROW);
        drawWindowSize(g2, new Point(checkBox.x, y + tile));
        drawNote(g2, frame);
        option(g2, GameText.BACK.text(), new Point(x, frame.y + tile * BACK_ROW), GraphicsInputUseCase.BACK_ROW);
    }

    private void drawCheckBox(Graphics2D g2, Point at) {
        g2.setStroke(new BasicStroke(BOX_STROKE));
        g2.drawRect(at.x, at.y, BOX_SIZE, BOX_SIZE);
        if (game.settings().fullScreen()) {
            g2.fillRect(at.x, at.y, BOX_SIZE, BOX_SIZE);
        }
    }

    // On the row of its name. In full screen the size is only kept for later: it is shown in gray with a note
    private void drawWindowSize(Graphics2D g2, Point at) {
        String value = GameText.WINDOW_SIZE_VALUE.formatted(game.settings().windowSize().label());
        g2.setColor(game.settings().fullScreen() ? Color.gray : Color.white);
        new StepArrows(value, GraphicsInputUseCase.WINDOW_SIZE_ROW).draw(g2, at, game.ui());
        g2.setColor(Color.white);
    }

    private void drawNote(Graphics2D g2, Point frame) {
        if (!game.settings().fullScreen()) {
            return;
        }
        int tile = game.dimensions().tileSize();
        g2.setColor(Color.gray);
        UiDraw.lines(g2, GameText.WINDOW_SIZE_IN_FULL_SCREEN.text(),
                new Point(frame.x + tile * NOTE_COL, frame.y + tile * NOTE_ROW), LINE_HEIGHT);
        g2.setColor(Color.white);
    }

    // Also remembers where the option is, so the mouse can point at it (cursor included)
    private void option(Graphics2D g2, String text, Point at, int optionIndex) {
        CURSOR.option(g2, text, at, game.ui().selectedOption == optionIndex);
        game.ui().addOptionArea(optionIndex, UiDraw.textArea(g2, text, at, CURSOR_OFFSET));
    }
}
