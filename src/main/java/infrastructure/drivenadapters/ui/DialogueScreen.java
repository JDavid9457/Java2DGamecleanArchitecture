package infrastructure.drivenadapters.ui;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;

import domain.usecase.view.gateway.ScreenView;

/** The dialogue box at the top of the screen, showing ui.dialogue(). */
public class DialogueScreen implements Screen {

    private static final float FONT_SIZE = 32f;
    private static final int LINE_HEIGHT = 40;
    // Size of the box, in tiles: it leaves this margin on the left and the right
    private static final int SIDE_MARGIN = 3;
    private static final int HEIGHT = 4;
    private static final int ARROW = 9;
    private static final int ARROW_MARGIN = 28;

    private final ScreenView game;

    public DialogueScreen(ScreenView game) {
        this.game = game;
    }

    @Override
    public void draw(Graphics2D g2) {
        int tile = game.dimensions().tileSize();
        int margin = tile * SIDE_MARGIN;
        Rectangle box = new Rectangle(margin, tile / 2, game.dimensions().screenWidth() - margin * 2, tile * HEIGHT);
        UiDraw.subWindow(g2, box);

        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, FONT_SIZE));
        UiDraw.lines(g2, game.ui().dialogue(), new Point(box.x + tile, box.y + tile), LINE_HEIGHT);
        if (game.ui().hasNextPage()) {
            drawMore(g2, box);
        }
    }

    // A small arrow in the corner: Enter turns the page
    private static void drawMore(Graphics2D g2, Rectangle box) {
        int x = box.x + box.width - ARROW_MARGIN;
        int y = box.y + box.height - ARROW_MARGIN;
        g2.fillPolygon(new int[] { x - ARROW, x + ARROW, x }, new int[] { y, y, y + ARROW }, 3);
    }
}
