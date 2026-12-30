package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;

import domain.usecase.view.gateway.ScreenView;
import domain.model.text.GameText;
import domain.usecase.input.SaveInputUseCase;

/**
 * After choosing a slot at a save point: the list stays behind, and a
 * window in the middle, in the same look, asks "Save your progress in Game 2?" with
 * Yes and No side by side.
 */
public class SaveScreen implements Screen {

    private static final float FONT_SIZE = 32f;
    private static final int LINE_HEIGHT = 40;
    private static final int CURSOR_OFFSET = 24;
    private static final MenuCursor CURSOR = new MenuCursor(CURSOR_OFFSET);
    // The window, in tiles: centered, 10 wide and 5 high
    private static final int WIDTH = 10;
    private static final int HEIGHT = 5;
    // Yes and No, in tiles from the left of the window
    private static final int YES_COL = 3;
    private static final int NO_COL = 6;
    private static final int CORNER = 35;
    // Extra space between the question and the top border
    private static final int TEXT_TOP = 12;
    // Space between Yes / No and the bottom border
    private static final int PADDING_BOTTOM = 8;

    private final ScreenView game;
    private final SlotsScreen slots;

    /** @param slots draws the list of slots behind the question, and gives its look */
    public SaveScreen(ScreenView game, SlotsScreen slots) {
        this.game = game;
        this.slots = slots;
    }

    @Override
    public void draw(Graphics2D g2) {
        slots.draw(g2);
        // The list is only a background now: its rows must not catch the mouse
        game.ui().clearMenuAreas();
        MenuLook look = slots.look();

        int tile = game.dimensions().tileSize();
        Rectangle box = new Rectangle((game.dimensions().screenWidth() - tile * WIDTH) / 2,
                (game.dimensions().screenHeight() - tile * HEIGHT) / 2, tile * WIDTH, tile * HEIGHT);
        // Solid under the window: the list behind must not show through the question
        g2.setColor(Color.black);
        g2.fillRoundRect(box.x, box.y, box.width, box.height, CORNER, CORNER);
        look.window(g2, box);

        g2.setColor(look.text());
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, FONT_SIZE));
        UiDraw.lines(g2, game.ui().dialogue(), new Point(box.x + tile, box.y + tile + TEXT_TOP), LINE_HEIGHT);

        int optionsY = box.y + box.height - tile / 2 - PADDING_BOTTOM;
        option(g2, GameText.YES.text(), new Point(box.x + tile * YES_COL, optionsY), SaveInputUseCase.YES);
        option(g2, GameText.NO.text(), new Point(box.x + tile * NO_COL, optionsY), SaveInputUseCase.NO);
    }

    // Drawn with the "&gt;" when selected, and clickable
    private void option(Graphics2D g2, String text, Point at, int optionIndex) {
        CURSOR.option(g2, text, at, game.ui().selectedOption == optionIndex);
        game.ui().addOptionArea(optionIndex, UiDraw.textArea(g2, text, at, CURSOR_OFFSET));
    }
}
