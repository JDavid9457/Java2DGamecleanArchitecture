package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

import domain.usecase.view.gateway.ScreenView;
import domain.model.character.CoreStats;
import domain.model.character.Experience;
import domain.model.text.GameText;
import domain.usecase.entity.PlayerUseCase;
import infrastructure.drivenadapters.render.SpriteRepository;

/** Player stats on the left, inventory (with cursor) on the right. */
public class CharacterScreen implements Screen {

    private static final float FONT_SIZE = 32f;
    private static final int LINE_HEIGHT = 35;
    // Stats window, in tiles
    private static final int FRAME_COL = 2;
    private static final int FRAME_WIDTH = 5;
    private static final int FRAME_HEIGHT = 10;
    // Inner margins of the window, in pixels
    private static final int LEFT_PADDING = 20;
    private static final int RIGHT_PADDING = 30;
    // Equipment rows: the images sit a bit above the text baseline
    private static final int IMAGE_RAISE = 24;
    private static final int WEAPON_GAP = 10;
    private static final int SHIELD_GAP = 15;

    private final ScreenView game;
    private final SpriteRepository sprites;
    private final InventoryPanel inventory;

    public CharacterScreen(ScreenView game, InventoryPanel inventory, SpriteRepository sprites) {
        this.game = game;
        this.sprites = sprites;
        this.inventory = inventory;
    }

    @Override
    public void draw(Graphics2D g2) {
        int tile = game.dimensions().tileSize();
        Rectangle frame = new Rectangle(tile * FRAME_COL, tile, tile * FRAME_WIDTH, tile * FRAME_HEIGHT);
        UiDraw.subWindow(g2, frame);

        g2.setColor(Color.white);
        g2.setFont(g2.getFont().deriveFont(FONT_SIZE));
        int y = drawStats(g2, frame);
        drawEquipment(g2, frame, y);

        inventory.draw(g2, game.player(), true);
        inventory.drawControls(g2);
    }

    // Name on the left, value aligned to the right. Returns the y after the last row.
    private int drawStats(Graphics2D g2, Rectangle frame) {
        PlayerUseCase p = game.player();
        Experience experience = p.growth().progress().experience();
        CoreStats stats = p.growth().progress().stats();
        String[][] rows = {
                { GameText.LEVEL.text(), String.valueOf(experience.level()) },
                { GameText.LIFE.text(), GameText.CURRENT_OF_MAX.formatted(p.life().current(), p.life().max()) },
                { GameText.MANA.text(), GameText.CURRENT_OF_MAX.formatted(p.mana().current(), p.mana().max()) },
                { GameText.STRENGTH.text(), String.valueOf(stats.strength()) },
                { GameText.DEXTERITY.text(), String.valueOf(stats.dexterity()) },
                { GameText.ATTACK.text(), String.valueOf(p.attack()) },
                { GameText.DEFENSE.text(), String.valueOf(p.defense()) },
                { GameText.EXP.text(), String.valueOf(experience.exp()) },
                { GameText.NEXT_LEVEL.text(), String.valueOf(experience.nextLevelExp()) },
                { GameText.COIN.text(), String.valueOf(p.wallet().coins()) },
        };

        int y = frame.y + game.dimensions().tileSize();
        for (String[] row : rows) {
            g2.drawString(row[0], labelX(frame), y);
            g2.drawString(row[1], UiDraw.rightAlignedX(g2, row[1], tailX(frame)), y);
            y += LINE_HEIGHT;
        }
        return y;
    }

    // Label on the left, item image on the right
    private void drawEquipment(Graphics2D g2, Rectangle frame, int y) {
        PlayerUseCase p = game.player();
        int imageX = tailX(frame) - game.dimensions().tileSize();
        g2.drawImage(sprites.image(p.equipment().weapon().image()), imageX, y - IMAGE_RAISE, null);
        g2.drawImage(sprites.image(p.equipment().shield().image()), imageX, y + game.dimensions()
                .tileSize() - IMAGE_RAISE, null);

        int weaponY = y + WEAPON_GAP;
        g2.drawString(GameText.WEAPON.text(), labelX(frame), weaponY);
        g2.drawString(GameText.SHIELD.text(), labelX(frame), weaponY + LINE_HEIGHT + SHIELD_GAP);
    }

    private static int labelX(Rectangle frame) {
        return frame.x + LEFT_PADDING;
    }

    private static int tailX(Rectangle frame) {
        return frame.x + frame.width - RIGHT_PADDING;
    }
}
