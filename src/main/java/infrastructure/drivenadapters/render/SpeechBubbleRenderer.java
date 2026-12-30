package infrastructure.drivenadapters.render;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;

import domain.usecase.view.gateway.WorldView;
import domain.usecase.entity.EntityUseCase;

/**
 * Draws what the characters say in a comic bubble over their heads, with a
 * little tail pointing at who talks. It is drawn after the light of the hour,
 * so it can be read at night too.
 */
public class SpeechBubbleRenderer {

    private static final float FONT_SIZE = 22f;
    private static final int PADDING = 6;
    private static final int ROUNDING = 14;
    private static final int TAIL = 8;
    private static final int BORDER = 2;
    // Bubbles stay this far inside the screen edges
    private static final int MARGIN = 4;
    private static final Color FILL = new Color(255, 255, 250);
    private static final Color INK = new Color(20, 20, 20);

    private final WorldView game;
    private final Camera camera;

    public SpeechBubbleRenderer(WorldView game) {
        this.game = game;
        this.camera = new Camera(game);
    }

    /** Draws the bubble of everyone on screen who is talking. */
    public void draw(Graphics2D g2) {
        Font before = g2.getFont();
        g2.setFont(before.deriveFont(Font.BOLD, FONT_SIZE));
        for (EntityUseCase entityUseCase : game.world().speakers(game.player())) {
            entityUseCase.speech().line().ifPresent(line -> drawBubble(g2, entityUseCase, line));
        }
        g2.setFont(before);
    }

    private void drawBubble(Graphics2D g2, EntityUseCase speaker, String line) {
        int tile = game.dimensions().tileSize();
        int headX = camera.toScreenX(speaker.worldX()) + tile / 2;
        int headY = camera.toScreenY(speaker.worldY())
                - Figure.above(speaker, tile);
        FontMetrics metrics = g2.getFontMetrics();
        int width = metrics.stringWidth(line) + 2 * PADDING;
        int height = metrics.getAscent() + 2 * PADDING;
        int x = Math.clamp(headX - width / 2L, MARGIN, Math.max(MARGIN, game.dimensions()
                .screenWidth() - width - MARGIN));
        int y = Math.max(MARGIN, headY - height - TAIL);
        Rectangle box = new Rectangle(x, y, width, height);

        Polygon tail = new Polygon(new int[] { headX - TAIL, headX + TAIL, headX },
                new int[] { box.y + box.height - 1, box.y + box.height - 1, box.y + box.height + TAIL }, 3);
        g2.setColor(FILL);
        g2.fillRoundRect(box.x, box.y, box.width, box.height, ROUNDING, ROUNDING);
        g2.fillPolygon(tail);
        g2.setColor(INK);
        g2.setStroke(new BasicStroke(BORDER));
        g2.drawRoundRect(box.x, box.y, box.width, box.height, ROUNDING, ROUNDING);
        g2.drawLine(headX - TAIL, box.y + box.height, headX, box.y + box.height + TAIL);
        g2.drawLine(headX + TAIL, box.y + box.height, headX, box.y + box.height + TAIL);
        g2.drawString(line, box.x + PADDING, box.y + PADDING + metrics.getAscent() - 2);
    }
}
