package infrastructure.drivenadapters.ui;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.item.Heart;
import domain.usecase.item.ManaCrystal;
import infrastructure.drivenadapters.render.SpriteRepository;

/** Hearts (life) and crystals (mana) in the top-left corner. */
public class PlayerStatusHud {

    // Each heart shows two life points: half a heart per point
    private static final int LIFE_PER_HEART = 2;
    private static final int CRYSTAL_SPACING = 35;
    // The crystals are a bit to the left of the hearts, one and a half tiles down
    private static final int CRYSTAL_SHIFT_LEFT = 5;
    private static final double CRYSTAL_ROW = 1.5;

    private final GameContext game;
    private final SpriteRepository sprites;
    private final BufferedImage heartFull;
    private final BufferedImage heartHalf;
    private final BufferedImage heartBlank;
    private final BufferedImage crystalFull;
    private final BufferedImage crystalBlank;

    public PlayerStatusHud(GameContext game, SpriteRepository sprites) {
        this.game = game;
        this.sprites = sprites;

        Entity heart = new Heart(game);
        heartFull = sprites.image(heart.image);
        heartHalf = sprites.image(heart.image2);
        heartBlank = sprites.image(heart.image3);

        Entity crystal = new ManaCrystal(game);
        crystalFull = sprites.image(crystal.image);
        crystalBlank = sprites.image(crystal.image2);
    }

    public void draw(Graphics2D g2) {
        drawLife(g2);
        drawMana(g2);
    }

    private void drawLife(Graphics2D g2) {
        int startX = game.dimensions.tileSize() / 2;
        int y = game.dimensions.tileSize() / 2;

        // Empty hearts for the max life
        int x = startX;
        for (int i = 0; i < game.player().life().max() / LIFE_PER_HEART; i++) {
            g2.drawImage(heartBlank, x, y, null);
            x += game.dimensions.tileSize();
        }

        // Half or full hearts for the current life
        x = startX;
        for (int i = 0; i < game.player().life().current(); i += LIFE_PER_HEART) {
            g2.drawImage(heartHalf, x, y, null);
            if (i + 1 < game.player().life().current()) {
                g2.drawImage(heartFull, x, y, null);
            }
            x += game.dimensions.tileSize();
        }
    }

    private void drawMana(Graphics2D g2) {
        int startX = game.dimensions.tileSize() / 2 - CRYSTAL_SHIFT_LEFT;
        int y = (int) (game.dimensions.tileSize() * CRYSTAL_ROW);

        for (int i = 0; i < game.player().mana().max(); i++) {
            g2.drawImage(crystalBlank, startX + i * CRYSTAL_SPACING, y, null);
        }
        for (int i = 0; i < game.player().mana().current(); i++) {
            g2.drawImage(crystalFull, startX + i * CRYSTAL_SPACING, y, null);
        }
    }
}
