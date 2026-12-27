package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.Arrays;
import java.util.List;

import domain.model.hack.HackOrder;
import domain.model.hack.PasswordPuzzle;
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

    private static final Color TRIED = new Color(70, 125, 100);
    private static final Color MATCH = new Color(255, 205, 70);
    private static final int WORD_COLUMNS = 2;
    private static final int WORDS_LEFT = 60;
    private static final int WORD_WIDTH = 190;
    private static final int MATCH_LEFT = 90;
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
        switch (game.hacking().phase()) {
            case MENU -> drawMenu(g2, GameText.HACK_MENU_TITLE, GameText.HACK_MENU);
            case ALIGNING -> game.hacking().signal().ifPresent(signal -> drawSignal(g2, signal));
            case GUESSING -> game.hacking().password().ifPresent(password -> drawPassword(g2, password));
            case CHOOSING -> drawMenu(g2, GameText.HACK_CHOOSE,
                    Arrays.stream(HackOrder.values()).map(GameText.HACK_ORDERS::get).toList());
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
        Point corner = drawPhone(g2, GameText.HACK_TITLE, SIGNAL_HEIGHT);
        lines.draw(g2, signal, new Rectangle(corner.x, corner.y + LINES_TOP, WIDTH, HELP_BASELINE - LINES_TOP));
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, HELP_SIZE));
        g2.setColor(TEXT);
        String help = GameText.HACK_HELP + "   " + GameText.HACK_TRIES.formatted(signal.mistakesLeft());
        g2.drawString(help, UiDraw.centeredX(g2, help, game.dimensions().screenWidth()), corner.y + HELP_BASELINE);
    }

    private void drawPassword(Graphics2D g2, PasswordPuzzle password) {
        int rows = Math.ceilDiv(password.words().size(), WORD_COLUMNS);
        int helpBaseline = OPTIONS_BASELINE + rows * OPTION_HEIGHT;
        Point corner = drawPhone(g2, GameText.PASSWORD_TITLE, helpBaseline + OPTIONS_BOTTOM);
        for (int i = 0; i < password.words().size(); i++) {
            Point at = new Point(corner.x + WORDS_LEFT + i / rows * WORD_WIDTH,
                    corner.y + OPTIONS_BASELINE + i % rows * OPTION_HEIGHT);
            drawWord(g2, password, i, at);
        }
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, HELP_SIZE));
        g2.setColor(TEXT);
        String help = GameText.PASSWORD_HELP + "   " + GameText.HACK_TRIES.formatted(password.mistakesLeft());
        g2.drawString(help, UiDraw.centeredX(g2, help, game.dimensions().screenWidth()), corner.y + helpBaseline);
    }

    // A word already tried is dim, with how many letters it has in their place
    private void drawWord(Graphics2D g2, PasswordPuzzle password, int word, Point at) {
        boolean selected = game.ui().selectedOption == word;
        String text = password.words().get(word);
        Color normal = password.isTried(word) ? TRIED : TEXT;
        g2.setColor(selected ? SELECTED : normal);
        cursor.option(g2, text, at, selected);
        game.ui().addOptionArea(word, UiDraw.textArea(g2, text, at, CURSOR_OFFSET));
        if (password.isTried(word)) {
            g2.setColor(MATCH);
            g2.drawString(GameText.PASSWORD_MATCH.formatted(password.matches(word), text.length()), at.x + MATCH_LEFT, at.y);
        }
    }

    private void drawHelpStrip(Graphics2D g2) {
        int x = (game.dimensions().screenWidth() - STRIP_WIDTH) / 2;
        int y = game.dimensions().screenHeight() - STRIP_HEIGHT - BOTTOM_MARGIN;
        g2.setColor(GLASS);
        g2.fillRoundRect(x, y, STRIP_WIDTH, STRIP_HEIGHT, ROUNDING / 2, ROUNDING / 2);
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, HELP_SIZE));
        g2.setColor(TEXT);
        String help = GameText.HACK_PLACE_HELP;
        g2.drawString(help, UiDraw.centeredX(g2, help, game.dimensions().screenWidth()), y + STRIP_BASELINE);
    }
}
