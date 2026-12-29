package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.Arrays;
import java.util.List;

import domain.model.hack.HackOrder;
import domain.model.hack.SignalPuzzle;
import domain.usecase.text.GameText;
import domain.usecase.view.ScreenView;

/**
 * The phone over the game, which goes on behind it: hack or not, the signal
 * to line up and, once in, what the robot can be told. To choose a place only
 * a strip of help is left, so the ground can be seen.
 */
public class HackScreen implements Screen {

    private static final int WIDTH = 440;
    private static final int BOTTOM_MARGIN = 14;
    private static final int ROUNDING = 34;
    private static final int BEZEL = 14;
    private static final Color CASE = new Color(28, 30, 38);
    private static final Color GLASS = new Color(8, 34, 30);
    private static final Color TEXT = new Color(150, 255, 190);
    private static final Color SELECTED = Color.white;

    private static final float TITLE_SIZE = 24f;
    private static final float HELP_SIZE = 18f;
    private static final int TITLE_BASELINE = 40;
    private static final int OPTIONS_LEFT = 90;
    private static final int OPTIONS_BASELINE = 76;
    private static final int OPTION_HEIGHT = 30;
    private static final int OPTIONS_BOTTOM = 26;
    private static final int CURSOR_OFFSET = 26;

    private static final int SIGNAL_HEIGHT = 196;
    private static final int LINES_TOP = 54;
    private static final int HELP_BASELINE = 172;
    private static final int STRIP_WIDTH = 520;
    private static final int STRIP_HEIGHT = 40;
    private static final int STRIP_BASELINE = 26;

    private final ScreenView game;
    private final Screen playing;
    private final MenuCursor cursor = new MenuCursor(CURSOR_OFFSET);
    private final SignalLines lines = new SignalLines();
    private final TerminalPanel terminal;

    /**
     * @param game    what to draw, not null
     * @param playing the screen of the game, drawn under the phone; not null
     */
    public HackScreen(ScreenView game, Screen playing) {
        this.game = game;
        this.playing = playing;
        this.terminal = new TerminalPanel(game);
    }

    @Override
    public void draw(Graphics2D g2) {
        playing.draw(g2);
        switch (game.hacking().phase()) {
            case MENU -> drawMenu(g2, GameText.HACK_MENU_TITLE.text(), GameText.HACK_MENU.lines());
            case ALIGNING -> game.hacking().signal().ifPresent(signal -> drawSignal(g2, signal));
            case GUESSING -> game.hacking().terminal().ifPresent(screen -> terminal.draw(g2, screen));
            case CHOOSING -> drawMenu(g2, GameText.HACK_CHOOSE.text(),
                    Arrays.stream(HackOrder.values()).map(GameText::orderName).map(GameText::text).toList());
            case PLACING -> drawHelpStrip(g2);
            case OFF -> {
                // Nothing over the game
            }
        }
    }

    // The case and the glass, with the title; returns its top left corner
    private Point drawPhone(Graphics2D g2, String title, int height) {
        Point corner = new Point((game.dimensions().screenWidth() - WIDTH) / 2,
                game.dimensions().screenHeight() - height - BOTTOM_MARGIN);
        g2.setColor(CASE);
        g2.fillRoundRect(corner.x, corner.y, WIDTH, height, ROUNDING, ROUNDING);
        g2.setColor(GLASS);
        g2.fillRoundRect(corner.x + BEZEL, corner.y + BEZEL, WIDTH - BEZEL * 2, height - BEZEL * 2, ROUNDING / 2,
                ROUNDING / 2);
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, TITLE_SIZE));
        g2.setColor(TEXT);
        g2.drawString(title, UiDraw.centeredX(g2, title, game.dimensions().screenWidth()), corner.y + TITLE_BASELINE);
        return corner;
    }

    private void drawMenu(Graphics2D g2, String title, List<String> options) {
        Point corner = drawPhone(g2, title, OPTIONS_BASELINE + options.size() * OPTION_HEIGHT - OPTION_HEIGHT
                + OPTIONS_BOTTOM);
        for (int i = 0; i < options.size(); i++) {
            Point at = new Point(corner.x + OPTIONS_LEFT, corner.y + OPTIONS_BASELINE + i * OPTION_HEIGHT);
            boolean selected = game.ui().selectedOption == i;
            g2.setColor(selected ? SELECTED : TEXT);
            cursor.option(g2, options.get(i), at, selected);
            game.ui().addOptionArea(i, UiDraw.textArea(g2, options.get(i), at, CURSOR_OFFSET));
        }
    }

    private void drawSignal(Graphics2D g2, SignalPuzzle signal) {
        Point corner = drawPhone(g2, GameText.HACK_TITLE.text(), SIGNAL_HEIGHT);
        lines.draw(g2, signal, new Rectangle(corner.x, corner.y + LINES_TOP, WIDTH, HELP_BASELINE - LINES_TOP));
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, HELP_SIZE));
        g2.setColor(TEXT);
        String help = GameText.HACK_HELP.text() + "   " + GameText.HACK_TRIES.formatted(signal.mistakesLeft());
        g2.drawString(help, UiDraw.centeredX(g2, help, game.dimensions().screenWidth()), corner.y + HELP_BASELINE);
    }

    private void drawHelpStrip(Graphics2D g2) {
        int x = (game.dimensions().screenWidth() - STRIP_WIDTH) / 2;
        int y = game.dimensions().screenHeight() - STRIP_HEIGHT - BOTTOM_MARGIN;
        g2.setColor(GLASS);
        g2.fillRoundRect(x, y, STRIP_WIDTH, STRIP_HEIGHT, ROUNDING / 2, ROUNDING / 2);
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, HELP_SIZE));
        g2.setColor(TEXT);
        String help = GameText.HACK_PLACE_HELP.text();
        g2.drawString(help, UiDraw.centeredX(g2, help, game.dimensions().screenWidth()), y + STRIP_BASELINE);
    }
}
