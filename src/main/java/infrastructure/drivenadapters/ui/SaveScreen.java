package infrastructure.drivenadapters.ui;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;

import domain.usecase.GameContext;
import domain.usecase.input.SaveInput;
import domain.usecase.text.GameText;

/** At a save point: the question in the dialogue box and a small Yes / No window under it. */
public class SaveScreen implements Screen {

    private static final int CURSOR_OFFSET = 24;
    private static final MenuCursor CURSOR = new MenuCursor(CURSOR_OFFSET);
    // The Yes / No window, in tiles: under the right end of the dialogue box
    private static final int MENU_COL = 15;
    private static final int MENU_ROW = 5;
    private static final int MENU_WIDTH = 3;
    private static final double MENU_HEIGHT = 2.5;

    private final GameContext game;
    private final DialogueScreen dialogue;

    /** @param dialogue draws the question (ui.currentDialogue) */
    public SaveScreen(GameContext game, DialogueScreen dialogue) {
        this.game = game;
        this.dialogue = dialogue;
    }

    @Override
    public void draw(Graphics2D g2) {
        dialogue.draw(g2);

        int tile = game.dimensions.tileSize();
        int x = tile * MENU_COL;
        int y = tile * MENU_ROW;
        UiDraw.subWindow(g2, new Rectangle(x, y, tile * MENU_WIDTH, (int) (tile * MENU_HEIGHT)));

        x += tile;
        y += tile;
        option(g2, GameText.YES, new Point(x, y), SaveInput.YES);
        option(g2, GameText.NO, new Point(x, y + tile), SaveInput.NO);
    }

    // Drawn with the "&gt;" when selected, and clickable
    private void option(Graphics2D g2, String text, Point at, int optionIndex) {
        CURSOR.option(g2, text, at, game.ui.selectedOption == optionIndex);
        game.ui.addOptionArea(optionIndex, UiDraw.textArea(g2, text, at, CURSOR_OFFSET));
    }
}
