package infrastructure.drivenadapters.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.Objects;

import domain.model.game.Ammo;
import domain.usecase.item.Gun;
import domain.usecase.item.Weapon;
import domain.usecase.view.ScreenView;
import infrastructure.drivenadapters.render.Flame;
import infrastructure.drivenadapters.render.SpriteRepository;

/**
 * A box at the top right, just left of the clock and lined up with its top,
 * with the picture of the weapon in the player's hand (sword or axe). It
 * changes as soon as another weapon is equipped. A hot tool (the chainsaw)
 * has a flame in the corner and a bar that empties as it cools down.
 */
public class WeaponHud {

    // Space between the box and the clock
    private static final int GAP = 10;
    private static final Color BACKGROUND = new Color(0, 0, 0, 150);
    private static final Color BORDER = Color.white;
    private static final float BORDER_WIDTH = 3f;
    private static final int CORNER = 14;
    private static final Color MARK = new Color(255, 214, 92);
    private static final float MARK_FONT = 24f;
    private static final int MARK_MARGIN = 5;
    private static final Color HEAT = new Color(240, 120, 24);
    private static final int HEAT_BAR_HEIGHT = 5;
    private static final int HEAT_BAR_MARGIN = 6;

    private final ScreenView game;
    private final SpriteRepository sprites;
    private long frames;

    /** @throws NullPointerException if an argument is null */
    public WeaponHud(ScreenView game, SpriteRepository sprites) {
        this.game = Objects.requireNonNull(game, "game");
        this.sprites = Objects.requireNonNull(sprites, "sprites");
    }

    /**
     * @param clock the part of the screen the clock takes (from {@link ClockHud#draw}), not null
     */
    public void draw(Graphics2D g2, Rectangle clock) {
        Rectangle box = box(clock);
        g2.setColor(BACKGROUND);
        g2.fillRoundRect(box.x, box.y, box.width, box.height, CORNER, CORNER);
        g2.setColor(BORDER);
        g2.setStroke(new BasicStroke(BORDER_WIDTH));
        g2.drawRoundRect(box.x, box.y, box.width, box.height, CORNER, CORNER);
        g2.setStroke(new BasicStroke());

        Weapon weapon = game.player().equipment().weapon();
        int tile = game.dimensions().tileSize();
        g2.drawImage(sprites.image(weapon.image()), box.x + (box.width - tile) / 2, box.y + (box.height - tile) / 2,
                tile, tile, null);
        drawMark(g2, box, weapon.mark());
        if (weapon instanceof Gun gun) {
            drawRounds(g2, box, game.player().loadedRound(gun));
        }
        frames++;
        weapon.overheat().filter(heat -> heat.isHot()).ifPresent(heat -> drawHeat(g2, box, heat.heatLeft()));
    }

    // "+2" in the bottom right corner of an improved weapon
    private static void drawMark(Graphics2D g2, Rectangle box, String mark) {
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, MARK_FONT));
        g2.setColor(MARK);
        g2.drawString(mark, box.x + box.width - g2.getFontMetrics().stringWidth(mark) - MARK_MARGIN,
                box.y + box.height - MARK_MARGIN);
    }

    // On the left of the box: what the gun would fire now, and how many are left
    private void drawRounds(Graphics2D g2, Rectangle box, Ammo round) {
        int size = box.width / 2;
        int x = box.x - GAP - box.width;
        int y = box.y + (box.height - size) / 2;
        g2.setColor(BACKGROUND);
        g2.fillRoundRect(x, y, box.width, size, CORNER, CORNER);
        g2.drawImage(sprites.image(AmmoPictures.of(round)), x + MARK_MARGIN, y, size, size, null);
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, MARK_FONT));
        g2.setColor(BORDER);
        g2.drawString(String.valueOf(game.player().pouch().count(round)), x + size + 2 * MARK_MARGIN,
                y + size / 2 + g2.getFontMetrics().getAscent() / 2);
    }

    // The flame in the top right corner and the bar of the heat left along the bottom
    private void drawHeat(Graphics2D g2, Rectangle box, double heatLeft) {
        int flame = box.width / 2;
        g2.drawImage(sprites.image(Flame.at(frames)), box.x + box.width - flame, box.y, flame, flame, null);
        int barWidth = box.width - 2 * HEAT_BAR_MARGIN;
        int y = box.y + box.height - HEAT_BAR_MARGIN - HEAT_BAR_HEIGHT;
        g2.setColor(HEAT);
        g2.fillRect(box.x + HEAT_BAR_MARGIN, y, (int) Math.round(barWidth * heatLeft), HEAT_BAR_HEIGHT);
    }

    /**
     * @param clock the part of the screen the clock takes, not null
     * @return where the box is: a square as tall as the clock row, just left of it
     */
    public Rectangle box(Rectangle clock) {
        return new Rectangle(clock.x - GAP - clock.height, clock.y, clock.height, clock.height);
    }
}
