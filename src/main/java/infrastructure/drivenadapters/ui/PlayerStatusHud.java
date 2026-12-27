package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import domain.model.game.Ammo;
import domain.model.game.Sprite;
import domain.usecase.item.BulletproofVest;
import domain.usecase.item.Heart;
import domain.usecase.item.ManaCrystal;
import domain.usecase.view.ScreenView;
import infrastructure.drivenadapters.render.SpriteRepository;

/**
 * Hearts (life) and crystals (mana) in the top-left corner and, under them,
 * the stones, bottles and bullets carried (only those there are some of)
 * and, while a speed tonic works, a lightning with the time it has left.
 */
public class PlayerStatusHud {

    // Each heart shows two life points: half a heart per point
    private static final int LIFE_PER_HEART = 2;
    private static final int CRYSTAL_SPACING = 35;
    // The crystals are a bit to the left of the hearts, one and a half tiles down
    private static final int CRYSTAL_SHIFT_LEFT = 5;
    private static final double CRYSTAL_ROW = 1.5;
    // The stones row, under the crystals
    private static final double STONES_ROW = 2.3;
    private static final float STONES_FONT = 26f;
    private static final int TEXT_SHADOW = 2;
    private static final double SUPPLY_ROW_HEIGHT = 0.8;
    private static final Sprite HASTE = Sprite.tile("objects/haste");
    private static final Color HASTE_COLOR = new Color(70, 170, 255);
    private static final int HASTE_BAR_WIDTH = 90;
    private static final int HASTE_BAR_HEIGHT = 10;
    private static final Map<Ammo, Sprite> PICTURES = Map.of(
            Ammo.STONE, Sprite.tile("projectile/stone"),
            Ammo.BOTTLE, Sprite.tile("objects/bottle"),
            Ammo.BULLET, Sprite.tile("objects/bullets"),
            Ammo.BATTERY, Sprite.tile("objects/battery"),
            Ammo.GRENADE, Sprite.tile("projectile/grenade_1"),
            Ammo.MOLOTOV, Sprite.tile("projectile/molotov_1"));

    private final ScreenView game;
    private final SpriteRepository sprites;
    private final BufferedImage heartFull;
    private final BufferedImage heartHalf;
    private final BufferedImage heartBlank;
    private final BufferedImage crystalFull;
    private final BufferedImage crystalBlank;
    private final Map<Ammo, BufferedImage> pictures = new EnumMap<>(Ammo.class);
    private final BufferedImage hasteIcon;

    public PlayerStatusHud(ScreenView game, SpriteRepository sprites) {
        this.game = game;
        this.sprites = sprites;

        heartFull = sprites.image(Heart.FULL);
        heartHalf = sprites.image(Heart.HALF);
        heartBlank = sprites.image(Heart.BLANK);

        crystalFull = sprites.image(ManaCrystal.FULL);
        crystalBlank = sprites.image(ManaCrystal.BLANK);
        PICTURES.forEach((kind, sprite) -> pictures.put(kind, sprites.image(sprite)));
        hasteIcon = sprites.image(HASTE);
    }

    /** @return the y just under the last row drawn, so messages can go below it */
    public int draw(Graphics2D g2) {
        drawLife(g2);
        drawMana(g2);
        int y = drawSupplies(g2);
        Optional<BulletproofVest> vest = game.player().equipment().vest();
        if (vest.isPresent()) {
            drawSupply(g2, sprites.image(BulletproofVest.PICTURE), vest.get().shotsLeft(), y);
            y += (int) (game.dimensions().tileSize() * SUPPLY_ROW_HEIGHT);
        }
        if (game.player().haste().isActive()) {
            drawHaste(g2, y);
            y += (int) (game.dimensions().tileSize() * SUPPLY_ROW_HEIGHT);
        }
        return y;
    }

    // The lightning of the speed tonic and a bar of the time it has left
    private void drawHaste(Graphics2D g2, int y) {
        int tile = game.dimensions().tileSize();
        int x = tile / 2 - CRYSTAL_SHIFT_LEFT;
        g2.drawImage(hasteIcon, x, y, null);
        int barX = x + tile;
        int barY = y + (tile - HASTE_BAR_HEIGHT) / 2;
        g2.setColor(Color.black);
        g2.fillRect(barX - 1, barY - 1, HASTE_BAR_WIDTH + 2, HASTE_BAR_HEIGHT + 2);
        g2.setColor(HASTE_COLOR);
        g2.fillRect(barX, barY, (int) Math.round(HASTE_BAR_WIDTH * game.player().haste().left()), HASTE_BAR_HEIGHT);
    }

    // One row for each thing carried that there is some of: its picture and "x 12"
    private int drawSupplies(Graphics2D g2) {
        int tile = game.dimensions().tileSize();
        int y = (int) (tile * STONES_ROW);
        for (Ammo kind : Ammo.values()) {
            int count = game.player().pouch().count(kind);
            if (count > 0) {
                drawSupply(g2, pictures.get(kind), count, y);
                y += (int) (tile * SUPPLY_ROW_HEIGHT);
            }
        }
        return y;
    }

    private void drawSupply(Graphics2D g2, BufferedImage picture, int count, int y) {
        int tile = game.dimensions().tileSize();
        int x = tile / 2 - CRYSTAL_SHIFT_LEFT;
        g2.drawImage(picture, x, y, null);
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, STONES_FONT));
        String text = "x " + count;
        int textX = x + tile;
        int textY = y + tile / 2 + g2.getFontMetrics().getAscent() / 2 - TEXT_SHADOW;
        g2.setColor(Color.black);
        g2.drawString(text, textX + TEXT_SHADOW, textY + TEXT_SHADOW);
        g2.setColor(Color.white);
        g2.drawString(text, textX, textY);
    }

    private void drawLife(Graphics2D g2) {
        int startX = game.dimensions().tileSize() / 2;
        int y = game.dimensions().tileSize() / 2;

        // Empty hearts for the max life
        int x = startX;
        for (int i = 0; i < game.player().life().max() / LIFE_PER_HEART; i++) {
            g2.drawImage(heartBlank, x, y, null);
            x += game.dimensions().tileSize();
        }

        // Half or full hearts for the current life
        x = startX;
        for (int i = 0; i < game.player().life().current(); i += LIFE_PER_HEART) {
            g2.drawImage(heartHalf, x, y, null);
            if (i + 1 < game.player().life().current()) {
                g2.drawImage(heartFull, x, y, null);
            }
            x += game.dimensions().tileSize();
        }
    }

    private void drawMana(Graphics2D g2) {
        int startX = game.dimensions().tileSize() / 2 - CRYSTAL_SHIFT_LEFT;
        int y = (int) (game.dimensions().tileSize() * CRYSTAL_ROW);

        for (int i = 0; i < game.player().mana().max(); i++) {
            g2.drawImage(crystalBlank, startX + i * CRYSTAL_SPACING, y, null);
        }
        for (int i = 0; i < game.player().mana().current(); i++) {
            g2.drawImage(crystalFull, startX + i * CRYSTAL_SPACING, y, null);
        }
    }
}
