package infrastructure.drivenadapters.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.Objects;

import domain.usecase.GameContext;
import domain.usecase.item.Weapon;
import infrastructure.drivenadapters.render.SpriteRepository;

/**
 * A box at the top right, just left of the clock and lined up with its top,
 * with the picture of the weapon in the player's hand (sword or axe). It
 * changes as soon as another weapon is equipped.
 */
public class WeaponHud {

    // Size of the box, in tiles
    private static final float BOX_TILES = 1.5f;
    // Space between the box and the clock
    private static final int GAP = 10;
    private static final Color BACKGROUND = new Color(0, 0, 0, 150);
    private static final Color BORDER = Color.white;
    private static final float BORDER_WIDTH = 3f;
    private static final int CORNER = 14;

    private final GameContext game;
    private final SpriteRepository sprites;

    /** @throws NullPointerException if an argument is null */
    public WeaponHud(GameContext game, SpriteRepository sprites) {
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
        int tile = game.dimensions.tileSize();
        g2.drawImage(sprites.image(weapon.down1), box.x + (box.width - tile) / 2, box.y + (box.height - tile) / 2,
                tile, tile, null);
    }

    /**
     * @param clock the part of the screen the clock takes, not null
     * @return where the box is: left of the clock, its top lined up with the clock's
     */
    public Rectangle box(Rectangle clock) {
        int size = Math.round(game.dimensions.tileSize() * BOX_TILES);
        return new Rectangle(clock.x - GAP - size, clock.y, size, size);
    }
}
