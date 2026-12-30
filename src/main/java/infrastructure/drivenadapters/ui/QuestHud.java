package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import domain.usecase.view.gateway.ScreenView;

/** What the player has to do now, in a small box at the top of the screen, between the hearts and the clock. */
public class QuestHud {

    private static final float FONT_SIZE = 24f;
    private static final int LINE_HEIGHT = 24;
    private static final int TOP = 14;
    private static final int PADDING = 10;
    private static final int CORNER = 14;
    // The middle of the free space, and the longest a line can be
    private static final double CENTRE = 0.52;
    private static final int LONGEST = 260;
    private static final Color BACKGROUND = new Color(0, 0, 0, 150);
    private static final Color MARK = new Color(255, 214, 92);

    private final ScreenView game;

    /** @throws NullPointerException if game is null */
    public QuestHud(ScreenView game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    public void draw(Graphics2D g2) {
        game.guide().objective().ifPresent(words -> draw(g2, words));
    }

    private void draw(Graphics2D g2, String words) {
        g2.setFont(g2.getFont().deriveFont(Font.PLAIN, FONT_SIZE));
        List<String> lines = new ArrayList<>();
        words.lines().forEach(line -> lines.addAll(wrap(g2, line)));
        int width = lines.stream().mapToInt(g2.getFontMetrics()::stringWidth).max().orElse(0) + 2 * PADDING;
        int x = (int) (game.dimensions().screenWidth() * CENTRE) - width / 2;
        g2.setColor(BACKGROUND);
        g2.fillRoundRect(x, TOP, width, lines.size() * LINE_HEIGHT + PADDING, CORNER, CORNER);
        g2.setColor(MARK);
        int y = TOP + LINE_HEIGHT;
        for (String line : lines) {
            g2.drawString(line, x + (width - g2.getFontMetrics().stringWidth(line)) / 2, y);
            g2.setColor(Color.white);
            y += LINE_HEIGHT;
        }
    }

    // As many words in each line as fit
    private static List<String> wrap(Graphics2D g2, String text) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && g2.getFontMetrics().stringWidth(line + " " + word) > LONGEST) {
                lines.add(line.toString());
                line.setLength(0);
            }
            line.append(line.isEmpty() ? "" : " ").append(word);
        }
        lines.add(line.toString());
        return lines;
    }
}
