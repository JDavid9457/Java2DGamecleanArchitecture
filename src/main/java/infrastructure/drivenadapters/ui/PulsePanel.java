package infrastructure.drivenadapters.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import domain.usecase.view.gateway.ScreenView;
import domain.model.geometry.Box;
import domain.model.hack.PulsePuzzle;
import domain.model.hack.PulseWave.Dial;
import domain.model.hack.PulseWave;
import domain.model.menu.MenuArea;
import domain.model.text.GameText;
import domain.usecase.input.PulseInputUseCase;

/**
 * The electronic pulse, over the whole game: the signal to copy, the one of the player with its dials, and the time.
 */
class PulsePanel {

    private static final Color BRIGHT = new Color(34, 197, 94);
    private static final Color DIM = new Color(26, 118, 62);
    private static final Color CAUGHT = new Color(74, 255, 140);
    private static final Color GRID = new Color(10, 46, 26);
    private static final Color YOURS = new Color(96, 150, 84);
    private static final Color GLOW = new Color(34, 197, 94, 40);
    private static final Color MATCH = new Color(250, 204, 21);
    private static final Color MISTAKE = new Color(239, 68, 68);
    private static final Color TRACK = new Color(62, 62, 62);

    private static final Rectangle FRAME = new Rectangle(150, 120, 660, 396);
    private static final int PADDING = 24;
    private static final int LEFT = FRAME.x + PADDING;
    private static final int GRAPH_WIDTH = FRAME.width - PADDING * 2;
    private static final int GRAPH_HEIGHT = 104;
    private static final int TARGET_TOP = 154;
    private static final int YOURS_TOP = 290;
    private static final int LABEL_GAP = 8;
    private static final int GRID_COLUMNS = 8;
    private static final int GRID_ROWS = 4;

    private static final Point CLOCK = new Point(480, 50);
    private static final int CLOCK_RADIUS = 32;
    private static final int GLOW_RINGS = 4;
    private static final int COUNTS_BASELINE = 110;
    private static final int HELP_BASELINE = 542;
    private static final float COUNT_SIZE = 24f;
    private static final float LABEL_SIZE = 20f;
    private static final float NEWS_SIZE = 28f;
    // The signal of the player trembles this much when it is nothing like the target
    private static final double NOISE = 9;

    private static final int DIALS_TOP = 416;
    private static final int DIAL_ROW = 28;
    private static final int TRACK_LEFT = 310;
    private static final int TRACK_WIDTH = 400;
    private static final int TRACK_HEIGHT = 8;
    private static final int KNOB = 18;
    private static final Rectangle BUTTON = new Rectangle(390, 472, 180, 34);

    private final ScreenView game;
    private final PulseTrace target = new PulseTrace(new Rectangle(LEFT, TARGET_TOP, GRAPH_WIDTH, GRAPH_HEIGHT));
    private final PulseTrace yours = new PulseTrace(new Rectangle(LEFT, YOURS_TOP, GRAPH_WIDTH, GRAPH_HEIGHT));

    /** @param game what to draw, not null */
    PulsePanel(ScreenView game) {
        this.game = game;
    }

    void draw(Graphics2D g2, PulsePuzzle pulse) {
        g2.setColor(Color.black);
        g2.fillRect(0, 0, game.dimensions().screenWidth(), game.dimensions().screenHeight());
        Object smooth = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawClock(g2, pulse);
        drawCounts(g2, pulse);
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(BRIGHT);
        g2.draw(FRAME);
        drawGraph(g2, TARGET_TOP);
        drawGraph(g2, YOURS_TOP);
        drawSignals(g2, pulse);
        drawDial(g2, pulse, Dial.FREQUENCY, GameText.HACK_PULSE_FREQUENCY);
        drawDial(g2, pulse, Dial.AMPLITUDE, GameText.HACK_PULSE_AMPLITUDE);
        drawButton(g2);
        drawCentered(g2, GameText.HACK_PULSE_HELP, HELP_BASELINE, DIM);
        g2.setStroke(new BasicStroke(1f));
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, smooth);
    }

    // The time left: a pie that is eaten from the top
    private static void drawClock(Graphics2D g2, PulsePuzzle pulse) {
        g2.setColor(GLOW);
        for (int ring = GLOW_RINGS; ring > 0; ring--) {
            fillCircle(g2, CLOCK, CLOCK_RADIUS + ring * 3);
        }
        g2.setColor(Color.black);
        fillCircle(g2, CLOCK, CLOCK_RADIUS);
        g2.setColor(BRIGHT);
        int size = CLOCK_RADIUS * 2;
        g2.fillArc(CLOCK.x - CLOCK_RADIUS, CLOCK.y - CLOCK_RADIUS, size, size, 90,
                -(int) Math.ceil(360 * pulse.timeLeft()));
        g2.setStroke(new BasicStroke(2f));
        g2.drawOval(CLOCK.x - CLOCK_RADIUS, CLOCK.y - CLOCK_RADIUS, size, size);
    }

    private static void fillCircle(Graphics2D g2, Point center, int radius) {
        g2.fillOval(center.x - radius, center.y - radius, radius * 2, radius * 2);
    }

    private void drawCounts(Graphics2D g2, PulsePuzzle pulse) {
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, COUNT_SIZE));
        g2.setColor(BRIGHT);
        g2.drawString(GameText.HACK_PULSE_LOCKED.formatted(pulse.locked(), pulse.rules().signals()), FRAME.x,
                COUNTS_BASELINE);
        String mistakes = GameText.HACK_PULSE_MISTAKES.formatted(pulse.mistakes(), pulse.rules().mistakes());
        g2.setColor(MISTAKE);
        g2.drawString(mistakes, UiDraw.rightAlignedX(g2, mistakes, FRAME.x + FRAME.width), COUNTS_BASELINE);
        String match = GameText.HACK_PULSE_MATCH.formatted(pulse.match());
        g2.setColor(pulse.isAlike() ? BRIGHT : MATCH);
        g2.drawString(match, UiDraw.centeredX(g2, match, game.dimensions().screenWidth()), COUNTS_BASELINE);
    }

    // Once they are alike, both shine and it is said
    private void drawSignals(Graphics2D g2, PulsePuzzle pulse) {
        boolean caught = pulse.isAlike();
        double noise = NOISE * (PulseWave.MAX - pulse.match()) / PulseWave.MAX;
        PulseTrace.Look clean = new PulseTrace.Look(caught ? CAUGHT : BRIGHT, 0, caught);
        target.draw(g2, pulse.target(), clean, pulse.framesUsed());
        yours.draw(g2, pulse.yours(), caught ? clean : new PulseTrace.Look(YOURS, noise, false), pulse.framesUsed());
        drawCentered(g2, GameText.HACK_PULSE_TARGET, TARGET_TOP - LABEL_GAP, DIM);
        if (caught) {
            drawNews(g2);
        } else {
            drawCentered(g2, GameText.HACK_PULSE_YOURS, YOURS_TOP - LABEL_GAP, DIM);
        }
    }

    private void drawNews(Graphics2D g2) {
        String news = GameText.HACK_PULSE_CAUGHT.text();
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, NEWS_SIZE));
        g2.setColor(CAUGHT);
        g2.drawString(news, UiDraw.centeredX(g2, news, game.dimensions().screenWidth()), YOURS_TOP - LABEL_GAP + 1);
    }

    private static void drawGraph(Graphics2D g2, int top) {
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(GRID);
        for (int column = 1; column < GRID_COLUMNS; column++) {
            int x = LEFT + GRAPH_WIDTH * column / GRID_COLUMNS;
            g2.drawLine(x, top, x, top + GRAPH_HEIGHT);
        }
        for (int row = 1; row < GRID_ROWS; row++) {
            int y = top + GRAPH_HEIGHT * row / GRID_ROWS;
            g2.drawLine(LEFT, y, LEFT + GRAPH_WIDTH, y);
        }
        g2.setColor(DIM);
        g2.drawRect(LEFT, top, GRAPH_WIDTH, GRAPH_HEIGHT);
    }

    private void drawDial(Graphics2D g2, PulsePuzzle pulse, Dial dial, GameText label) {
        int middle = DIALS_TOP + dial.ordinal() * DIAL_ROW;
        int value = pulse.yours().at(dial);
        int filled = TRACK_WIDTH * value / PulseWave.MAX;
        boolean selected = game.ui().selectedOption == dial.ordinal();
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, LABEL_SIZE));
        g2.setColor(selected ? Color.white : DIM);
        g2.drawString(label.text(), LEFT, middle + 6);
        g2.setColor(TRACK);
        g2.fillRoundRect(TRACK_LEFT, middle - TRACK_HEIGHT / 2, TRACK_WIDTH, TRACK_HEIGHT, TRACK_HEIGHT, TRACK_HEIGHT);
        g2.setColor(BRIGHT);
        g2.fillRoundRect(TRACK_LEFT, middle - TRACK_HEIGHT / 2, filled, TRACK_HEIGHT, TRACK_HEIGHT, TRACK_HEIGHT);
        String number = String.valueOf(value);
        g2.drawString(number, UiDraw.rightAlignedX(g2, number, LEFT + GRAPH_WIDTH), middle + 6);
        g2.setColor(selected ? Color.white : BRIGHT);
        fillCircle(g2, new Point(TRACK_LEFT + filled, middle), KNOB / 2);
        game.ui().addMenuArea(MenuArea.slider(dial.ordinal(),
                new Box(TRACK_LEFT, middle - DIAL_ROW / 2, TRACK_WIDTH, DIAL_ROW)));
    }

    private void drawButton(Graphics2D g2) {
        boolean selected = game.ui().selectedOption == PulseInputUseCase.LOCK_ROW;
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(selected ? BRIGHT : Color.black);
        g2.fill(BUTTON);
        g2.setColor(BRIGHT);
        g2.draw(BUTTON);
        drawCentered(g2, GameText.HACK_PULSE_LOCK, BUTTON.y + 23, selected ? Color.black : BRIGHT);
        game.ui().addOptionArea(PulseInputUseCase.LOCK_ROW, new Box(BUTTON.x, BUTTON.y, BUTTON.width, BUTTON.height));
    }

    private void drawCentered(Graphics2D g2, GameText text, int baseline, Color color) {
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, LABEL_SIZE));
        g2.setColor(color);
        g2.drawString(text.text(), UiDraw.centeredX(g2, text.text(), game.dimensions().screenWidth()), baseline);
    }
}
