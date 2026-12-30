package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import domain.usecase.view.gateway.WorldView;
import domain.usecase.object.WorldObjectUseCase;
import domain.usecase.tile.InteractiveTileUseCase;

/**
 * Draws the current map: tiles first, then interactive tiles, then the entities, the rain, the light of the hour and
 * what the characters say.
 */
public class WorldRenderer {

    private final WorldView game;
    private final SpriteRepository sprites;
    private final RenderSystem renderSystem;
    private final ShadowPainter shadows;
    private final TreeRenderer trees;
    private final TileManager tileManager;
    private final LightingRenderer lighting;
    private final RainRenderer rain;
    private final SpeechBubbleRenderer bubbles;
    private final PhoneMarksRenderer phone;
    private final AlteredSight sight;
    private final BufferedImage picture;
    private final Graphics2D canvas;

    public WorldRenderer(WorldView game, TileManager tileManager, SpriteRepository sprites) {
        this.game = game;
        this.sprites = sprites;
        this.tileManager = tileManager;
        this.renderSystem = new RenderSystem(game, sprites);
        this.shadows = new ShadowPainter(game);
        this.trees = new TreeRenderer(game, shadows, new Sway(game));
        this.lighting = new LightingRenderer(game);
        this.rain = new RainRenderer(game);
        this.bubbles = new SpeechBubbleRenderer(game);
        this.phone = new PhoneMarksRenderer(game);
        this.sight = new AlteredSight(game, sprites);
        this.picture = new BufferedImage(game.dimensions().screenWidth(), game.dimensions().screenHeight(),
                BufferedImage.TYPE_INT_RGB);
        this.canvas = picture.createGraphics();
    }

    /** Reads in the background the pictures of everyone in the world, so that meeting them does not stop the game. */
    public void preload() {
        sprites.preload(Stream.of(game.world().npcs, game.world().monsters)
                .flatMap(Stream::of).flatMap(Stream::of).filter(Objects::nonNull)
                .flatMap(someone -> someone.walkSprites().all().stream()).distinct().toList());
    }

    public void draw(Graphics2D g2) {
        sight.draw(g2, this::drawWorld);
    }

    private void drawWorld(Graphics2D g2) {
        canvas.setFont(g2.getFont());
        drawScene(canvas);
        g2.drawImage(picture, 0, 0, null);
    }

    // On a picture of its own, whose pixels the rain and the night can darken
    private void drawScene(Graphics2D g2) {
        tileManager.draw(g2);
        trees.draw(g2);
        List<WorldObjectUseCase> entities = game.world().entitiesToDraw(game.player());
        drawShadows(g2, entities);

        for (InteractiveTileUseCase tile : game.world().interactiveTilesHere()) {
            if (tile != null) {
                renderSystem.draw(g2, tile);
            }
        }

        for (WorldObjectUseCase entity : entities) {
            renderSystem.draw(g2, entity);
        }

        rain.draw(g2, picture);
        lighting.draw(picture);
        phone.draw(g2);
        bubbles.draw(g2);
    }

    // On the ground, under everything that stands on it
    private void drawShadows(Graphics2D g2, List<WorldObjectUseCase> entities) {
        for (InteractiveTileUseCase tile : game.world().interactiveTilesHere()) {
            if (tile != null) {
                renderSystem.drawShadow(g2, tile, shadows);
            }
        }
        for (WorldObjectUseCase entity : entities) {
            renderSystem.drawShadow(g2, entity, shadows);
        }
    }
}
