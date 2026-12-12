package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;

import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.tile.InteractiveTile;

/** Draws the current map: tiles first, then interactive tiles, then the entities. */
public class WorldRenderer {

    private final GameContext game;
    private final RenderSystem renderSystem;
    private final TileManager tileManager;

    public WorldRenderer(GameContext game, TileManager tileManager, SpriteRepository sprites) {
        this.game = game;
        this.tileManager = tileManager;
        this.renderSystem = new RenderSystem(game, sprites);
    }

    public void draw(Graphics2D g2) {
        tileManager.draw(g2);

        for (InteractiveTile tile : game.world.interactiveTiles[game.world.currentMap]) {
            if (tile != null) {
                renderSystem.draw(g2, tile);
            }
        }

        for (Entity entity : game.world.entitiesToDraw(game.player())) {
            renderSystem.draw(g2, entity);
        }
    }
}
