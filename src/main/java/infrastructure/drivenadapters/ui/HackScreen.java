package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.util.List;

import domain.model.geometry.Direction;
import domain.model.hack.HackOrder;
import domain.model.hack.HackPuzzle;
import domain.usecase.text.GameText;
import domain.usecase.view.ScreenView;

/**
 * The phone over the game, which goes on behind it: the arrows to repeat with
 * the time that is left and, once in, what the robot can be told.
 */
public class HackScreen implements Screen {

    private static final int WIDTH = 440;
    private static final int HEIGHT = 190;
    private static final int BOTTOM_MARGIN = 14;
    private static final int ROUNDING = 34;
    private static final int BEZEL = 14;
    private static final Color CASE = new Color(28, 30, 38);
    private static final Color GLASS = new Color(8, 34, 30);
    private static final Color TEXT = new Color(150, 255, 190);
    private static final Color DONE = new Color(70, 215, 110);
    private static final Color NEXT = Color.white;
    private static final Color LATER = new Color(60, 110, 92);
    private static final Color HURRY = new Color(240, 80, 60);
    private static final double HURRY_BELOW = 0.35;
    private static final float TITLE_SIZE = 24f;
    private static final float KEY_SIZE = 18f;
    private static final int TITLE_BASELINE = 40;
    private static final int ARROW = 40;
    private static final int ARROW_GAP = 26;
    private static final int ARROWS_TOP = 56;
    private static final int KEY_BASELINE = 116;
    private static final int BAR_TOP = 142;
    private static final int BAR_HEIGHT = 14;
    private static final int BAR_MARGIN = 40;
    private static final int OPTIONS_LEFT = 90;
    private static final int OPTIONS_BASELINE = 82;
    private static final int OPTION_HEIGHT = 36;
    private static final int CURSOR_OFFSET = 26;

    private final ScreenView game;
    private final Screen playing;
    private final MenuCursor cursor = new MenuCursor(CURSOR_OFFSET);

    /**
     * @param game    what to draw, not null
     * @param playing the screen of the game, drawn under the phone; not null
     */
    public HackScreen(ScreenView game, Screen playing) {
        this.game = game;
        this.playing = playing;
    }

    @Override
    public void draw(Graphics2D g2) {
        playing.draw(g2);
        game.hacking().puzzle().ifPresent(puzzle -> drawPhone(g2, puzzle));
    }

    private void drawPhone(Graphics2D g2, HackPuzzle puzzle) {
        Point corner = new Point((game.dimensions().screenWidth() - WIDTH) / 2,
                game.dimensions().screenHeight() - HEIGHT - BOTTOM_MARGIN);
        g2.setColor(CASE);
        g2.fillRoundRect(corner.x, corner.y, WIDTH, HEIGHT, ROUNDING, ROUNDING);
        g2.setColor(GLASS);
        g2.fillRoundRect(corner.x + BEZEL, corner.y + BEZEL, WIDTH - BEZEL * 2, HEIGHT - BEZEL * 2, ROUNDING / 2,
                ROUNDING / 2);

        boolean in = game.hacking().isChoosing();
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, TITLE_SIZE));
        g2.setColor(TEXT);
        String title = in ? GameText.HACK_CHOOSE : GameText.HACK_TITLE;
        g2.drawString(title, UiDraw.centeredX(g2, title, game.dimensions().screenWidth()), corner.y + TITLE_BASELINE);
        if (in) {
            drawOrders(g2, corner);
        } else {
            drawCode(g2, puzzle, corner);
            drawTime(g2, puzzle, corner);
        }
    }

    private void drawCode(Graphics2D g2, HackPuzzle puzzle, Point corner) {
        List<Direction> code = puzzle.code();
        int x = corner.x + (WIDTH - code.size() * ARROW - (code.size() - 1) * ARROW_GAP) / 2;
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, KEY_SIZE));
        for (int i = 0; i < code.size(); i++) {
            g2.setColor(colorOf(i, puzzle.entered()));
            g2.fillPolygon(arrow(code.get(i), new Rectangle(x, corner.y + ARROWS_TOP, ARROW, ARROW)));
            String key = GameText.keyOf(code.get(i));
            g2.drawString(key, x + (ARROW - g2.getFontMetrics().stringWidth(key)) / 2, corner.y + KEY_BASELINE);
            x += ARROW + ARROW_GAP;
        }
    }

    private static Color colorOf(int position, int entered) {
        if (position < entered) {
            return DONE;
        }
        return position == entered ? NEXT : LATER;
    }

    // A triangle that points that way and fills the box
    private static Polygon arrow(Direction way, Rectangle box) {
        int centerX = box.x + box.width / 2;
        int centerY = box.y + box.height / 2;
        int half = box.width / 2;
        Polygon arrow = new Polygon();
        arrow.addPoint(centerX + way.dx() * half, centerY + way.dy() * half);
        arrow.addPoint(centerX - way.dx() * half + way.dy() * half, centerY - way.dy() * half + way.dx() * half);
        arrow.addPoint(centerX - way.dx() * half - way.dy() * half, centerY - way.dy() * half - way.dx() * half);
        return arrow;
    }

    private static void drawTime(Graphics2D g2, HackPuzzle puzzle, Point corner) {
        int width = WIDTH - BAR_MARGIN * 2;
        g2.setColor(LATER);
        g2.fillRect(corner.x + BAR_MARGIN, corner.y + BAR_TOP, width, BAR_HEIGHT);
        g2.setColor(puzzle.timeLeft() < HURRY_BELOW ? HURRY : DONE);
        g2.fillRect(corner.x + BAR_MARGIN, corner.y + BAR_TOP, (int) (width * puzzle.timeLeft()), BAR_HEIGHT);
    }

    private void drawOrders(Graphics2D g2, Point corner) {
        HackOrder[] orders = HackOrder.values();
        for (int i = 0; i < orders.length; i++) {
            String text = GameText.HACK_ORDERS.get(orders[i]);
            Point at = new Point(corner.x + OPTIONS_LEFT, corner.y + OPTIONS_BASELINE + i * OPTION_HEIGHT);
            boolean selected = game.ui().selectedOption == i;
            g2.setColor(selected ? NEXT : TEXT);
            cursor.option(g2, text, at, selected);
            game.ui().addOptionArea(i, UiDraw.textArea(g2, text, at, CURSOR_OFFSET));
        }
    }
}
