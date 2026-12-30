package infrastructure.drivenadapters.render;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

import domain.usecase.view.gateway.WorldView;
import domain.model.pathfinding.GridPoint;
import domain.model.text.GameText;
import domain.usecase.entity.EntityUseCase;

/**
 * What the phone adds to the world: the key to press, over the robot that can be hacked, and the place to send it to.
 */
public class PhoneMarksRenderer {

    private static final int KEY_SIZE = 28;
    private static final int ROUNDING = 8;
    private static final int GAP = 6;
    private static final float FONT_SIZE = 24f;
    private static final Color KEY = new Color(8, 34, 30, 230);
    private static final Color GLOW = new Color(70, 215, 110);
    private static final Color NO = new Color(240, 80, 60);
    private static final int MARK_ALPHA = 80;
    private static final int MARK_BORDER = 3;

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
        game.markedPlace().ifPresent(place -> drawMark(g2, place));
    }

    // Red where a robot cannot stand
    private void drawMark(Graphics2D g2, GridPoint place) {
        int tile = game.dimensions().tileSize();
        int map = game.world().currentMap();
        boolean solid = game.tileMap().isSolid(map, place.col(), place.row())
                || game.tileMap().isWater(map, place.col(), place.row());
        int x = camera.toScreenX(place.col() * tile);
        int y = camera.toScreenY(place.row() * tile);
        Color color = solid ? NO : GLOW;
        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), MARK_ALPHA));
        g2.fillRect(x, y, tile, tile);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(MARK_BORDER));
        g2.drawRect(x + 1, y + 1, tile - 2, tile - 2);
    }

    private void drawKey(Graphics2D g2, EntityUseCase robot) {
        int x = camera.toScreenX(robot.worldX()) + (game.dimensions().tileSize() - KEY_SIZE) / 2;
        int y = camera.toScreenY(robot.worldY()) - KEY_SIZE - GAP
                - Figure.above(robot, game.dimensions().tileSize());
        g2.setColor(KEY);
        g2.fillRoundRect(x, y, KEY_SIZE, KEY_SIZE, ROUNDING, ROUNDING);
        g2.setColor(GLOW);
        g2.setStroke(new BasicStroke(2));
        g2.drawRoundRect(x, y, KEY_SIZE, KEY_SIZE, ROUNDING, ROUNDING);
        Font before = g2.getFont();
        g2.setFont(before.deriveFont(Font.BOLD, FONT_SIZE));
        int textX = x + (KEY_SIZE - g2.getFontMetrics().stringWidth(GameText.HACK_KEY.text())) / 2 + 1;
        g2.drawString(GameText.HACK_KEY.text(), textX, y + (KEY_SIZE + g2.getFontMetrics().getAscent()) / 2 - 2);
        g2.setFont(before);
    }
}
