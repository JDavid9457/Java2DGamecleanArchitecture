package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;

import domain.usecase.GameContext;
import domain.usecase.entity.Entity;
import domain.usecase.tile.InteractiveTile;

/** Draws the current map: tiles first, then interactive tiles, then the entities, the rain, the light of the hour and what the characters say. */
public class WorldRenderer {

    private final GameContext game;
    private final RenderSystem renderSystem;
    private final TileManager tileManager;
    private final LightingRenderer lighting;
    private final RainRenderer rain;
    private final SpeechBubbleRenderer bubbles;

    public WorldRenderer(GameContext game, TileManager tileManager, SpriteRepository sprites) {
        this.game = game;
        this.tileManager = tileManager;
        this.renderSystem = new RenderSystem(game, sprites);
        this.lighting = new LightingRenderer(game);
        this.rain = new RainRenderer(game);
        this.bubbles = new SpeechBubbleRenderer(game);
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

        rain.draw(g2);
        lighting.draw(g2);
        bubbles.draw(g2);
    }
}
