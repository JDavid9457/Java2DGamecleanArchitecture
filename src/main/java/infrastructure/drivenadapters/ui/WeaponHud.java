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
 * A box in the top right corner, under the clock, with the picture of the
 * weapon in the player's hand (sword or axe). It changes as soon as another
 * weapon is equipped.
 */
public class WeaponHud {

    // Size of the box and its distance from the edges, in tiles
    private static final float BOX_TILES = 1.5f;
    private static final float MARGIN_TILES = 0.4f;
    // The box starts under the clock
    private static final float TOP_TILES = 1.3f;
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

    public void draw(Graphics2D g2) {
        Rectangle box = box();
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

    /** @return where the box is on the screen */
    public Rectangle box() {
        int tile = game.dimensions.tileSize();
        int size = Math.round(tile * BOX_TILES);
        int x = game.dimensions.screenWidth() - Math.round(tile * MARGIN_TILES) - size;
        return new Rectangle(x, Math.round(tile * TOP_TILES), size, size);
    }
}
