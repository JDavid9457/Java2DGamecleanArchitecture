package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;
import java.awt.Point;

import domain.usecase.tile.InteractiveTile;

/** Interactive tiles (trees, trunks) always show the same image. */
public class InteractiveTileRenderer implements EntityRenderer<InteractiveTile> {

    private final Camera camera;
    private final SpriteRepository sprites;

    public InteractiveTileRenderer(Camera camera, SpriteRepository sprites) {
        this.camera = camera;
        this.sprites = sprites;
    }

    /** Only what still stands: a tree, a vein. */
    @Override
    public void drawShadow(Graphics2D g2, InteractiveTile entity, ShadowPainter shadows) {
        if (entity.isDestructible() && camera.isVisible(entity)) {
            shadows.drawFor(g2, sprites.image(entity.walkFrame()),
                    new Point(camera.toScreenX(entity.worldX()), camera.toScreenY(entity.worldY())));
        }
    }

    @Override
    public void draw(Graphics2D g2, InteractiveTile entity) {
        if (camera.isVisible(entity)) {
            g2.drawImage(sprites.image(entity.walkFrame()), camera.toScreenX(entity.worldX()), camera.toScreenY(entity.worldY()), null);
        }
    }
}
