package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

import domain.usecase.view.gateway.ScreenView;

/**
 * During normal play: life/mana, the clock, the weapon in hand, the money,
 * the little map and the pick-up messages ("You got a Key!"); under them, red edges when badly hurt.
 */
public class PlayScreen implements Screen {

    private static final float FONT_SIZE = 32f;
    private static final int SHADOW_OFFSET = 2;
    private static final int LINE_HEIGHT = 50;
    // The first message is shown this many tiles from the top
    private static final int FIRST_MESSAGE_ROW = 4;
    private static final int MESSAGE_GAP = 8;

    private final ScreenView game;
    private final PlayerStatusHud hud;
    private final TopRightHud corner;
    private final MinimapHud minimap;
    private final DamageVignette damage;
    private final QuestHud quest;

    public PlayScreen(ScreenView game, PlayerStatusHud hud, TopRightHud corner, MinimapHud minimap) {
        this.game = game;
        this.hud = hud;
        this.corner = corner;
        this.minimap = minimap;
        this.damage = new DamageVignette(game);
        this.quest = new QuestHud(game);
    }

    @Override
    public void draw(Graphics2D g2) {
        damage.draw(g2);
        int hudBottom = hud.draw(g2);
        corner.draw(g2);
        minimap.draw(g2);
        quest.draw(g2);
        drawMessages(g2, hudBottom);
    }

    // Under everything on the left (hearts, mana, stones...), never on top of it
    private void drawMessages(Graphics2D g2, int hudBottom) {
        int x = game.dimensions().tileSize();
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, FONT_SIZE));
        int y = Math.max(game.dimensions().tileSize() * FIRST_MESSAGE_ROW,
                hudBottom + MESSAGE_GAP + g2.getFontMetrics().getAscent());

        for (String message : game.ui().getMessages()) {
            // Text with a small black shadow
            g2.setColor(Color.black);
            g2.drawString(message, x + SHADOW_OFFSET, y + SHADOW_OFFSET);
            g2.setColor(Color.white);
            g2.drawString(message, x, y);
            y += LINE_HEIGHT;
        }
    }
}
