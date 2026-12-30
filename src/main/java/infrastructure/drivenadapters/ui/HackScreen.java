package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import domain.usecase.view.gateway.ScreenView;
import domain.model.hack.CircuitPuzzle;
import domain.model.hack.CommandPuzzle;
import domain.model.hack.ExploitPuzzle;
import domain.model.hack.HackOrder;
import domain.model.hack.HackPhase;
import domain.model.hack.HackTechnique;
import domain.model.hack.SignalPuzzle;
import domain.model.text.GameText;
import domain.usecase.entity.EntityUseCase;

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
    private static final int WEAK_SPOT_HEIGHT = 28;

    private static final int SIGNAL_HEIGHT = 196;
    private static final int COMMANDS_HEIGHT = 186;
    private static final int GRID_HEIGHT = 272;
    private static final int LINES_TOP = 54;
    private static final int HELP_BASELINE = 172;
    private static final int STRIP_WIDTH = 520;
    private static final int STRIP_HEIGHT = 40;
    private static final int STRIP_BASELINE = 26;

    private final ScreenView game;
    private final Screen playing;
    private final MenuCursor cursor = new MenuCursor(CURSOR_OFFSET);
    private final SignalLines lines = new SignalLines();
    private final HackMiniGames miniGames;
    private final TerminalPanel terminal;
    private final PulsePanel pulse;

    /**
     * @param game    what to draw, not null
     * @param playing the screen of the game, drawn under the phone; not null
     */
    public HackScreen(ScreenView game, Screen playing) {
        this.game = game;
        this.playing = playing;
        this.miniGames = new HackMiniGames(game);
        this.terminal = new TerminalPanel(game);
        this.pulse = new PulsePanel(game);
    }

    @Override
    public void draw(Graphics2D g2) {
        // The pulse is over all of it: what is behind cannot be seen
        if (game.hacking().phase() != HackPhase.PULSING) {
            playing.draw(g2);
        }
        switch (game.hacking().phase()) {
            case MENU -> drawHackMenu(g2);
            case ALIGNING -> game.hacking().signal().ifPresent(signal -> drawSignal(g2, signal));
            case GUESSING -> game.hacking().terminal().ifPresent(screen -> terminal.draw(g2, screen));
            case PULSING -> game.hacking().pulse().ifPresent(puzzle -> pulse.draw(g2, puzzle));
            case SCRIPTING -> game.hacking().commands().ifPresent(puzzle -> drawCommands(g2, puzzle));
            case WIRING -> game.hacking().circuits().ifPresent(puzzle -> drawCircuits(g2, puzzle));
            case EXPLOITING -> game.hacking().exploit().ifPresent(puzzle -> drawExploit(g2, puzzle));
            case CHOOSING -> drawMenu(g2, GameText.HACK_CHOOSE.text(),
                    Arrays.stream(HackOrder.values()).map(GameText::orderName).map(GameText::text).toList());
            case PLACING -> drawHelpStrip(g2);
            case OFF -> {
                // Nothing over the game
            }
        }
    }

    private void drawHackMenu(Graphics2D g2) {
        List<String> base = GameText.HACK_MENU.lines();
        String technique = GameText.HACK_MENU_TECHNIQUE
                .formatted(GameText.techniqueName(game.hacking().selectedTechnique()).text());
        List<String> options = List.of(base.get(0) + "  " + technique, base.get(1));
        Optional<HackTechnique> weakSpot = game.hacking().weakSpot();
        if (weakSpot.isEmpty()) {
            drawMenu(g2, GameText.HACK_MENU_TITLE.text(), options);
            return;
        }
        // Each model says its name and which way in is the easiest
        String name = game.hacking().robot().map(EntityUseCase::name).orElse("").toUpperCase(Locale.ROOT);
        Point corner = drawMenu(g2, name, options, WEAK_SPOT_HEIGHT);
        drawHelpLine(g2, corner.y + OPTIONS_BASELINE + options.size() * OPTION_HEIGHT,
                GameText.HACK_WEAK_SPOT.formatted(GameText.techniqueName(weakSpot.get()).text()));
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
        drawMenu(g2, title, options, 0);
    }

    // With some room under the options; returns the top left corner of the phone
    private Point drawMenu(Graphics2D g2, String title, List<String> options, int room) {
        Point corner = drawPhone(g2, title, OPTIONS_BASELINE + options.size() * OPTION_HEIGHT - OPTION_HEIGHT
                + OPTIONS_BOTTOM + room);
        for (int i = 0; i < options.size(); i++) {
            Point at = new Point(corner.x + OPTIONS_LEFT, corner.y + OPTIONS_BASELINE + i * OPTION_HEIGHT);
            boolean selected = game.ui().selectedOption == i;
            g2.setColor(selected ? SELECTED : TEXT);
            cursor.option(g2, options.get(i), at, selected);
            game.ui().addOptionArea(i, UiDraw.textArea(g2, options.get(i), at, CURSOR_OFFSET));
        }
        return corner;
    }

    private void drawSignal(Graphics2D g2, SignalPuzzle signal) {
        Point corner = drawPhone(g2, GameText.HACK_TITLE.text(), SIGNAL_HEIGHT);
        lines.draw(g2, signal, new Rectangle(corner.x, corner.y + LINES_TOP, WIDTH, HELP_BASELINE - LINES_TOP));
        drawHelpLine(g2, corner.y + HELP_BASELINE,
                GameText.HACK_HELP.text() + "   " + GameText.HACK_TRIES.formatted(signal.mistakesLeft()));
    }

    private void drawCommands(Graphics2D g2, CommandPuzzle puzzle) {
        Point corner = drawPhone(g2, GameText.HACK_COMMANDS_TITLE.text(), COMMANDS_HEIGHT);
        int helpY = COMMANDS_HEIGHT - 24;
        miniGames.drawCommands(g2, puzzle, new Rectangle(corner.x, corner.y + LINES_TOP, WIDTH, helpY - LINES_TOP));
        drawHelpLine(g2, corner.y + helpY,
                GameText.HACK_COMMANDS_HELP.text() + "   " + GameText.HACK_TRIES.formatted(puzzle.mistakesLeft()));
    }

    private void drawCircuits(Graphics2D g2, CircuitPuzzle puzzle) {
        Point corner = drawPhone(g2, GameText.HACK_CIRCUITS_TITLE.text(), GRID_HEIGHT);
        int helpY = GRID_HEIGHT - 24;
        miniGames.drawCircuits(g2, puzzle, new Rectangle(corner.x, corner.y + LINES_TOP, WIDTH, helpY - LINES_TOP));
        drawHelpLine(g2, corner.y + helpY,
                GameText.HACK_CIRCUITS_HELP.text() + "   " + GameText.HACK_CIRCUITS_MOVES.formatted(puzzle
                .movesLeft()));
    }

    private void drawExploit(Graphics2D g2, ExploitPuzzle puzzle) {
        Point corner = drawPhone(g2, GameText.HACK_EXPLOIT_TITLE.text(), GRID_HEIGHT);
        int helpY = GRID_HEIGHT - 24;
        miniGames.drawExploit(g2, puzzle, new Rectangle(corner.x, corner.y + LINES_TOP, WIDTH, helpY - LINES_TOP));
        drawHelpLine(g2, corner.y + helpY,
                GameText.HACK_EXPLOIT_HELP.text() + "   "
                        + GameText.HACK_EXPLOIT_NODES.formatted(puzzle.found(), puzzle.required()) + "   "
                        + GameText.HACK_TRIES.formatted(puzzle.mistakesLeft()));
    }

    private void drawHelpLine(Graphics2D g2, int baselineY, String text) {
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, HELP_SIZE));
        g2.setColor(TEXT);
        g2.drawString(text, UiDraw.centeredX(g2, text, game.dimensions().screenWidth()), baselineY);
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
