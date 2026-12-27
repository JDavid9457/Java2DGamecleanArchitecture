package infrastructure.drivenadapters.render;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

import domain.usecase.entity.Entity;
import domain.usecase.text.GameText;
import domain.usecase.view.WorldView;

/** What the phone adds to the world: the key to press, over the robot that can be hacked. */
public class PhoneMarksRenderer {

    private static final int KEY_SIZE = 28;
    private static final int ROUNDING = 8;
    private static final int GAP = 6;
    private static final float FONT_SIZE = 24f;
    private static final Color KEY = new Color(8, 34, 30, 230);
    private static final Color GLOW = new Color(70, 215, 110);

    private final WorldView game;
    private final Camera camera;

    /** @param game what to draw, not null */
    public PhoneMarksRenderer(WorldView game) {
        this.game = game;
        this.camera = new Camera(game);
    }

    /** Draws them over the world. */
    public void draw(Graphics2D g2) {
        // While it is talking, its bubble is in that place
        game.robotToHack().filter(robot -> robot.speech().line().isEmpty()).ifPresent(robot -> drawKey(g2, robot));
    }

    private void drawKey(Graphics2D g2, Entity robot) {
        int x = camera.toScreenX(robot.worldX()) + (game.dimensions().tileSize() - KEY_SIZE) / 2;
        int y = camera.toScreenY(robot.worldY()) - KEY_SIZE - GAP;
        g2.setColor(KEY);
        g2.fillRoundRect(x, y, KEY_SIZE, KEY_SIZE, ROUNDING, ROUNDING);
        g2.setColor(GLOW);
        g2.setStroke(new BasicStroke(2));
        g2.drawRoundRect(x, y, KEY_SIZE, KEY_SIZE, ROUNDING, ROUNDING);
        Font before = g2.getFont();
        g2.setFont(before.deriveFont(Font.BOLD, FONT_SIZE));
        int textX = x + (KEY_SIZE - g2.getFontMetrics().stringWidth(GameText.HACK_KEY)) / 2 + 1;
        g2.drawString(GameText.HACK_KEY, textX, y + (KEY_SIZE + g2.getFontMetrics().getAscent()) / 2 - 2);
        g2.setFont(before);
    }
}
