package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;
import java.util.List;

import domain.usecase.object.WorldObject;
import domain.usecase.tile.InteractiveTile;
import domain.usecase.view.WorldView;

/** Draws the current map: tiles first, then interactive tiles, then the entities, the rain, the light of the hour and what the characters say. */
public class WorldRenderer {

    private final WorldView game;
    private final RenderSystem renderSystem;
    private final ShadowPainter shadows;
    private final TreeRenderer trees;
    private final TileManager tileManager;
    private final LightingRenderer lighting;
    private final RainRenderer rain;
    private final SpeechBubbleRenderer bubbles;
    private final PhoneMarksRenderer phone;
    private final AlteredSight sight;

    public WorldRenderer(WorldView game, TileManager tileManager, SpriteRepository sprites) {
        this.game = game;
        this.tileManager = tileManager;
        this.renderSystem = new RenderSystem(game, sprites);
        this.shadows = new ShadowPainter(game);
        this.trees = new TreeRenderer(game, shadows, new Sway(game));
        this.lighting = new LightingRenderer(game);
        this.rain = new RainRenderer(game);
        this.bubbles = new SpeechBubbleRenderer(game);
        this.phone = new PhoneMarksRenderer(game);
        this.sight = new AlteredSight(game, sprites);
    }

    public void draw(Graphics2D g2) {
        sight.draw(g2, this::drawWorld);
    }

    private void drawWorld(Graphics2D g2) {
        tileManager.draw(g2);
        trees.draw(g2);
        List<WorldObject> entities = game.world().entitiesToDraw(game.player());
        drawShadows(g2, entities);

        for (InteractiveTile tile : game.world().interactiveTilesHere()) {
            if (tile != null) {
                renderSystem.draw(g2, tile);
            }
        }

        for (WorldObject entity : entities) {
            renderSystem.draw(g2, entity);
        }

        rain.draw(g2);
        lighting.draw(g2);
        phone.draw(g2);
        bubbles.draw(g2);
    }

    // On the ground, under everything that stands on it
    private void drawShadows(Graphics2D g2, List<WorldObject> entities) {
        for (InteractiveTile tile : game.world().interactiveTilesHere()) {
            if (tile != null) {
                renderSystem.drawShadow(g2, tile, shadows);
            }
        }
        for (WorldObject entity : entities) {
            renderSystem.drawShadow(g2, entity, shadows);
        }
    }
}
