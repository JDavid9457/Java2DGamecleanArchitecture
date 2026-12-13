package infrastructure.drivenadapters.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

import domain.usecase.GameContext;

/** During normal play: life/mana, the clock, the weapon in hand and the pick-up messages ("You got a Key!"). */
public class PlayScreen implements Screen {

    private static final float FONT_SIZE = 32f;
    private static final int SHADOW_OFFSET = 2;
    private static final int LINE_HEIGHT = 50;
    // The first message is shown this many tiles from the top
    private static final int FIRST_MESSAGE_ROW = 4;

    private final GameContext game;
    private final PlayerStatusHud hud;
    private final ClockHud clock;
    private final WeaponHud weapon;

    public PlayScreen(GameContext game, PlayerStatusHud hud, ClockHud clock, WeaponHud weapon) {
        this.game = game;
        this.hud = hud;
        this.clock = clock;
        this.weapon = weapon;
    }

    @Override
    public void draw(Graphics2D g2) {
        hud.draw(g2);
        clock.draw(g2);
        weapon.draw(g2);
        drawMessages(g2);
    }

    private void drawMessages(Graphics2D g2) {
        int x = game.dimensions.tileSize();
        int y = game.dimensions.tileSize() * FIRST_MESSAGE_ROW;
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, FONT_SIZE));

        for (String message : game.ui.getMessages()) {
            // Text with a small black shadow
            g2.setColor(Color.black);
            g2.drawString(message, x + SHADOW_OFFSET, y + SHADOW_OFFSET);
            g2.setColor(Color.white);
            g2.drawString(message, x, y);
            y += LINE_HEIGHT;
        }
    }
}
