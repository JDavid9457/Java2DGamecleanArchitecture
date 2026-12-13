package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;

import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.tile.InteractiveTile;

/** Draws the current map: tiles first, then interactive tiles, then the entities, then the light of the hour. */
public class WorldRenderer {

    private final GameContext game;
    private final RenderSystem renderSystem;
    private final TileManager tileManager;
    private final LightingRenderer lighting;

    public WorldRenderer(GameContext game, TileManager tileManager, SpriteRepository sprites) {
        this.game = game;
        this.tileManager = tileManager;
        this.renderSystem = new RenderSystem(game, sprites);
        this.lighting = new LightingRenderer(game);
    }

    public void draw(Graphics2D g2) {
        tileManager.draw(g2);

        for (InteractiveTile tile : game.world.interactiveTilesHere()) {
            if (tile != null) {
                renderSystem.draw(g2, tile);
            }
        }

        for (Entity entity : game.world.entitiesToDraw(game.player())) {
            renderSystem.draw(g2, entity);
        }

        lighting.draw(g2);
    }
}
