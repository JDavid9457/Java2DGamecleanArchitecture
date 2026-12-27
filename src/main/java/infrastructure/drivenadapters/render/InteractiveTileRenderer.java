package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;

import domain.usecase.tile.InteractiveTile;

/** Interactive tiles (trees, trunks) always show the same image. */
public class InteractiveTileRenderer implements EntityRenderer<InteractiveTile> {

    private final Camera camera;
    private final SpriteRepository sprites;

    public InteractiveTileRenderer(Camera camera, SpriteRepository sprites) {
        this.camera = camera;
        this.sprites = sprites;
    }

    @Override
    public void draw(Graphics2D g2, InteractiveTile entity) {
        if (camera.isVisible(entity)) {
            g2.drawImage(sprites.image(entity.walkFrame()), camera.toScreenX(entity.worldX()), camera.toScreenY(entity.worldY()), null);
        }
    }
}
