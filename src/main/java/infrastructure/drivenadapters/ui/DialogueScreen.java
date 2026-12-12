package infrastructure.drivenadapters.ui;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;

import domain.usecase.GameContext;

/** The dialogue box at the top of the screen, showing ui.currentDialogue. */
public class DialogueScreen implements Screen {

    private static final float FONT_SIZE = 32f;
    private static final int LINE_HEIGHT = 40;
    // Size of the box, in tiles: it leaves this margin on the left and the right
    private static final int SIDE_MARGIN = 3;
    private static final int HEIGHT = 4;

    private final GameContext game;

    public DialogueScreen(GameContext game) {
        this.game = game;
    }

    @Override
    public void draw(Graphics2D g2) {
        int tile = game.dimensions.tileSize();
        int margin = tile * SIDE_MARGIN;
        Rectangle box = new Rectangle(margin, tile / 2, game.dimensions.screenWidth() - margin * 2, tile * HEIGHT);
        UiDraw.subWindow(g2, box);

        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, FONT_SIZE));
        UiDraw.lines(g2, game.ui.currentDialogue, new Point(box.x + tile, box.y + tile), LINE_HEIGHT);
    }
}
