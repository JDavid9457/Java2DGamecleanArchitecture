package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.util.List;

import domain.model.geometry.Box;
import domain.model.hack.PasswordPuzzle;
import domain.model.hack.PasswordTerminal;
import domain.model.hack.PasswordTerminal.Entry;
import domain.model.text.GameText;
import domain.usecase.view.gateway.ScreenView;

/** The screen of a robot, over the whole game: its signs with the words among them, and what each try answered. */
class TerminalPanel {

    private static final Color CASE = new Color(28, 30, 38);
    private static final Color GLASS = new Color(6, 26, 23);
    private static final Color TEXT = new Color(150, 255, 190);
    private static final Color DIM = new Color(62, 122, 98);
    private static final Color MATCH = new Color(255, 205, 70);

    private static final int MARGIN = 14;
    private static final int BEZEL = 14;
    private static final int ROUNDING = 34;
    private static final int LEFT = 54;
    private static final float TITLE_SIZE = 28f;
    private static final float TEXT_SIZE = 22f;
    private static final int TITLE_BASELINE = 68;
    private static final int TRIES_BASELINE = 98;
    private static final int FIRST_LINE = 142;
    private static final int LINE_HEIGHT = 29;
    private static final int HELP_BASELINE = 486;
    private static final int HELP_HEIGHT = 27;

    // Each sign has a cell of its own, so that all the lines are equally long
    private static final int CELL = 14;
    private static final int COLUMN_WIDTH = 300;
    private static final int SIGNS_LEFT = 74;
    private static final int LOG_LEFT = 676;
    private static final int ANSWER_INDENT = 18;
    // The numbers at the beginning of the lines: only for the look
    private static final int FIRST_ADDRESS = 0xA400;
    private static final int ADDRESS_STEP = 16;

    private final ScreenView game;

    /** @param game what to draw, not null */
    TerminalPanel(ScreenView game) {
        this.game = game;
    }

    void draw(Graphics2D g2, PasswordTerminal terminal) {
        drawGlass(g2);
        drawHeader(g2, terminal.puzzle());
        for (int column = 0; column < PasswordTerminal.COLUMNS; column++) {
            for (int row = 0; row < PasswordTerminal.ROWS; row++) {
                drawLine(g2, terminal, column, row);
            }
        }
        for (int i = 0; i < terminal.entries().size(); i++) {
            drawEntry(g2, terminal, i);
        }
        drawLog(g2, terminal);
        g2.setColor(TEXT);
        UiDraw.lines(g2, GameText.TERMINAL_HELP.text(), new Point(LEFT, HELP_BASELINE), HELP_HEIGHT);
    }

    private void drawGlass(Graphics2D g2) {
        int width = game.dimensions().screenWidth() - MARGIN * 2;
        int height = game.dimensions().screenHeight() - MARGIN * 2;
        g2.setColor(CASE);
        g2.fillRoundRect(MARGIN, MARGIN, width, height, ROUNDING, ROUNDING);
        g2.setColor(GLASS);
        g2.fillRoundRect(MARGIN + BEZEL, MARGIN + BEZEL, width - BEZEL * 2, height - BEZEL * 2, ROUNDING / 2,
                ROUNDING / 2);
    }

    private void drawHeader(Graphics2D g2, PasswordPuzzle puzzle) {
        g2.setColor(TEXT);
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, TITLE_SIZE));
        g2.drawString(GameText.TERMINAL_TITLE.text(), LEFT, TITLE_BASELINE);
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, TEXT_SIZE));
        g2.setColor(MATCH);
        g2.drawString(GameText.HACK_TRIES.formatted(puzzle.mistakesLeft()), LEFT, TRIES_BASELINE);
    }

    private void drawLine(Graphics2D g2, PasswordTerminal terminal, int column, int row) {
        int x = LEFT + column * COLUMN_WIDTH;
        int y = FIRST_LINE + row * LINE_HEIGHT;
        int address = FIRST_ADDRESS + (column * PasswordTerminal.ROWS + row) * ADDRESS_STEP;
        g2.setColor(DIM);
        g2.drawString(GameText.TERMINAL_ADDRESS.formatted(address), x, y);
        drawSigns(g2, terminal.line(column, row), new Point(x + SIGNS_LEFT, y));
    }

    private static void drawSigns(Graphics2D g2, String signs, Point at) {
        for (int i = 0; i < signs.length(); i++) {
            String sign = signs.substring(i, i + 1);
            int width = g2.getFontMetrics().stringWidth(sign);
            g2.drawString(sign, at.x + i * CELL + (CELL - width) / 2, at.y);
        }
    }

    // Bright, so it can be told from the signs around it; the chosen one, dark over light
    private void drawEntry(Graphics2D g2, PasswordTerminal terminal, int index) {
        Entry entry = terminal.entries().get(index);
        Point at = new Point(LEFT + entry.column() * COLUMN_WIDTH + SIGNS_LEFT + entry.offset() * CELL,
                FIRST_LINE + entry.row() * LINE_HEIGHT);
        Box area = new Box(at.x - 2, at.y - LINE_HEIGHT + 8, entry.text().length() * CELL + 4, LINE_HEIGHT - 2);
        boolean selected = game.ui().selectedOption == index;
        boolean used = terminal.isUsed(index);
        g2.setColor(selected ? TEXT : GLASS);
        g2.fillRect(area.x(), area.y(), area.width(), area.height());
        Color free = selected ? GLASS : TEXT;
        g2.setColor(used ? DIM : free);
        String shown = terminal.line(entry.column(), entry.row())
                .substring(entry.offset(), entry.offset() + entry.text().length());
        drawSigns(g2, shown, at);
        game.ui().addOptionArea(index, area);
    }

    // What was tried, in order, and what the robot answered
    private static void drawLog(Graphics2D g2, PasswordTerminal terminal) {
        List<Integer> chosen = terminal.chosen();
        int y = FIRST_LINE;
        for (int index : chosen) {
            Entry entry = terminal.entries().get(index);
            g2.setColor(TEXT);
            g2.drawString(GameText.TERMINAL_TRIED.formatted(entry.text()), LOG_LEFT, y);
            g2.setColor(MATCH);
            g2.drawString(answer(terminal.puzzle(), entry), LOG_LEFT + ANSWER_INDENT, y + LINE_HEIGHT);
            y += LINE_HEIGHT * 2;
        }
    }

    private static String answer(PasswordPuzzle puzzle, Entry entry) {
        return entry.isHint() ? GameText.TERMINAL_REMOVED.text()
                : GameText.TERMINAL_MATCH.formatted(puzzle.matches(entry.word()), entry.text().length());
    }
}
