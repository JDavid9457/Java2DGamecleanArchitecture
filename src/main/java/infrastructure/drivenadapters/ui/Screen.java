package infrastructure.drivenadapters.ui;

import java.awt.Graphics2D;

/**
 * Draws what the player sees for one game state.
 * A screen only draws: it must not change the game (no buying, no state
 * changes). Those decisions live in domain.usecase.input.*Input.
 */
public interface Screen {
    void draw(Graphics2D g2);
}
