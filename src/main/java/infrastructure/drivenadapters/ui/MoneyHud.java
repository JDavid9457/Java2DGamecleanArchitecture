package infrastructure.drivenadapters.ui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.Objects;

import domain.usecase.view.gateway.ScreenView;

/**
 * The money the player has, always in sight: big green digits with a black
 * edge ("$00000800"), against the right edge just under the clock. When it
 * changes, the difference shows under it for a moment: "+$10" in green or
 * "-$400" in red, fading away.
 */
public class MoneyHud {

    private static final String FORMAT = "$%08d";
    private static final float FONT_SIZE = 36f;
    private static final float CHANGE_FONT_SIZE = 26f;
    private static final Color MONEY = new Color(80, 170, 70);
    private static final Color EARNED = new Color(120, 220, 100);
    private static final Color SPENT = new Color(230, 70, 60);
    private static final int OUTLINE = 3;
    private static final int GAP = 6;
    // How long the "+$10" stays, in frames
    private static final int CHANGE_FRAMES = 90;

    private final ScreenView game;
    private int lastMoney = -1;
    private int change;
    private int changeFramesLeft;

    /** @throws NullPointerException if game is null */
    public MoneyHud(ScreenView game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /**
     * @param above the part of the screen it goes under (the clock row), not null
     * @return where the money was drawn
     */
    public Rectangle draw(Graphics2D g2, Rectangle above) {
        int money = game.player().wallet().coins();
        noticeChange(money);
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, FONT_SIZE));
        String text = FORMAT.formatted(money);
        int width = g2.getFontMetrics().stringWidth(text);
        int right = above.x + above.width;
        int baseline = above.y + above.height + GAP + g2.getFontMetrics().getAscent();
        outlined(g2, text, new Point(right - width, baseline), MONEY);
        Rectangle drawn = new Rectangle(right - width, baseline - g2.getFontMetrics().getAscent(), width,
                g2.getFontMetrics().getHeight());
        drawChange(g2, right, drawn.y + drawn.height);
        return drawn;
    }

    // A new amount: remember by how much it changed (the first time is not a change)
    private void noticeChange(int money) {
        if (lastMoney >= 0 && money != lastMoney) {
            change = money - lastMoney;
            changeFramesLeft = CHANGE_FRAMES;
        }
        lastMoney = money;
    }

    private void drawChange(Graphics2D g2, int right, int top) {
        if (changeFramesLeft == 0) {
            return;
        }
        changeFramesLeft--;
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, CHANGE_FONT_SIZE));
        String text = (change > 0 ? "+$" : "-$") + Math.abs(change);
        int x = right - g2.getFontMetrics().stringWidth(text);
        Composite before = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) changeFramesLeft / CHANGE_FRAMES));
        outlined(g2, text, new Point(x, top + g2.getFontMetrics().getAscent()), change > 0 ? EARNED : SPENT);
        g2.setComposite(before);
    }

    private static void outlined(Graphics2D g2, String text, Point at, Color fill) {
        g2.setColor(Color.black);
        for (int dx = -OUTLINE; dx <= OUTLINE; dx += OUTLINE) {
            for (int dy = -OUTLINE; dy <= OUTLINE; dy += OUTLINE) {
                g2.drawString(text, at.x + dx, at.y + dy);
            }
        }
        g2.setColor(fill);
        g2.drawString(text, at.x, at.y);
    }
}
