package infrastructure.drivenadapters.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;

import domain.model.geometry.Box;
import domain.usecase.input.GraphicsInput;
import domain.usecase.input.MenuArea;
import domain.usecase.text.GameText;
import domain.usecase.view.ScreenView;

/**
 * Graphics page: full screen check box and the window size. Drawn over the
 * world during the game; over the title, on the black the UiRenderer paints.
 */
public class GraphicsScreen implements Screen {

    private static final int CURSOR_OFFSET = 25;
    private static final MenuCursor CURSOR = new MenuCursor(CURSOR_OFFSET);
    // The arrows are small: their clickable area is widened this much on each side
    private static final int ARROW_MARGIN = 10;
    private static final String LEFT_ARROW = "<";
    private static final String RIGHT_ARROW = ">";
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
    private static final int SIZE_VALUE_ROW = 5;
    private static final int NOTE_ROW = 6;
    private static final int BACK_ROW = 9;
    // Columns inside the window, in tiles from its left
    private static final double CHECK_BOX_COL = 4.5;
    private static final int SIZE_VALUE_COL = 2;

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
        g2.drawString(GameText.GRAPHICS, UiDraw.centeredX(g2, GameText.GRAPHICS, game.dimensions().screenWidth()),
                frame.y + tile);

        int x = frame.x + tile;
        int y = frame.y + tile * FIRST_OPTION_ROW;
        option(g2, GameText.FULL_SCREEN, new Point(x, y), GraphicsInput.FULL_SCREEN_ROW);
        Point checkBox = new Point(frame.x + (int) (tile * CHECK_BOX_COL), y - BOX_SIZE);
        drawCheckBox(g2, checkBox);
        game.ui().addOptionArea(GraphicsInput.FULL_SCREEN_ROW, new Box(checkBox.x, checkBox.y, BOX_SIZE, BOX_SIZE));
        option(g2, GameText.WINDOW_SIZE, new Point(x, y + tile), GraphicsInput.WINDOW_SIZE_ROW);
        drawWindowSize(g2, frame);
        option(g2, GameText.BACK, new Point(x, frame.y + tile * BACK_ROW), GraphicsInput.BACK_ROW);
    }

    private void drawCheckBox(Graphics2D g2, Point at) {
        g2.setStroke(new BasicStroke(BOX_STROKE));
        g2.drawRect(at.x, at.y, BOX_SIZE, BOX_SIZE);
        if (game.settings().fullScreen()) {
            g2.fillRect(at.x, at.y, BOX_SIZE, BOX_SIZE);
        }
    }

    // In full screen the size is only kept for later: it is shown in gray with a note
    private void drawWindowSize(Graphics2D g2, Point frame) {
        int tile = game.dimensions().tileSize();
        String value = GameText.WINDOW_SIZE_VALUE.formatted(game.settings().windowSize().label());
        boolean fullScreen = game.settings().fullScreen();

        g2.setColor(fullScreen ? Color.gray : Color.white);
        Point at = new Point(frame.x + tile * SIZE_VALUE_COL, frame.y + tile * SIZE_VALUE_ROW);
        g2.drawString(value, at.x, at.y);
        addArrowAreas(g2, value, at);
        if (fullScreen) {
            UiDraw.lines(g2, GameText.WINDOW_SIZE_IN_FULL_SCREEN,
                    new Point(frame.x + tile * SIZE_VALUE_COL, frame.y + tile * NOTE_ROW), LINE_HEIGHT);
        }
        g2.setColor(Color.white);
    }

    // "<" makes the window smaller and ">" bigger, also with the mouse
    private void addArrowAreas(Graphics2D g2, String value, Point at) {
        Box whole = UiDraw.textArea(g2, value, at, 0);
        Box left = UiDraw.textArea(g2, LEFT_ARROW, at, 0);
        Box right = UiDraw.textArea(g2, RIGHT_ARROW, new Point(whole.right(), at.y), 0)
                .movedBy(-UiDraw.textArea(g2, RIGHT_ARROW, at, 0).width(), 0);
        game.ui().addMenuArea(MenuArea.step(GraphicsInput.WINDOW_SIZE_ROW, widen(left), -1));
        game.ui().addMenuArea(MenuArea.step(GraphicsInput.WINDOW_SIZE_ROW, widen(right), 1));
    }

    private static Box widen(Box arrow) {
        return new Box(arrow.x() - ARROW_MARGIN, arrow.y(), arrow.width() + ARROW_MARGIN * 2, arrow.height());
    }

    // Also remembers where the option is, so the mouse can point at it (cursor included)
    private void option(Graphics2D g2, String text, Point at, int optionIndex) {
        CURSOR.option(g2, text, at, game.ui().selectedOption == optionIndex);
        game.ui().addOptionArea(optionIndex, UiDraw.textArea(g2, text, at, CURSOR_OFFSET));
    }
}
