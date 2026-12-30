package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.Objects;

import domain.model.game.Material;
import domain.usecase.tile.InteractiveTileUseCase;

/** Interactive tiles (trees, trunks) always show the same image. */
public class InteractiveTileRenderer implements EntityRenderer<InteractiveTileUseCase> {

    private final Camera camera;
    private final SpriteRepository sprites;
    private final Sway sway;

    /** @throws NullPointerException if any argument is null */
    public InteractiveTileRenderer(Camera camera, SpriteRepository sprites, Sway sway) {
        this.camera = Objects.requireNonNull(camera, "camera");
        this.sprites = Objects.requireNonNull(sprites, "sprites");
        this.sway = Objects.requireNonNull(sway, "sway");
    }

    /** Only what still stands: a tree, a vein. */
    @Override
    public void drawShadow(Graphics2D g2, InteractiveTileUseCase entity, ShadowPainter shadows) {
        if (entity.isDestructible() && camera.isVisible(entity)) {
            shadows.drawFor(g2, picture(entity), corner(entity));
        }
    }

    @Override
    public void draw(Graphics2D g2, InteractiveTileUseCase entity) {
        if (camera.isVisible(entity)) {
            Point at = corner(entity);
            g2.drawImage(picture(entity), at.x, at.y, null);
        }
    }

    // The wind bends a tree, not a stump nor a rock
    private static boolean bends(InteractiveTileUseCase entity) {
        return entity.isDestructible() && entity.material() == Material.WOOD;
    }

    private BufferedImage picture(InteractiveTileUseCase entity) {
        BufferedImage still = sprites.image(entity.walkFrame());
        int tile = still.getWidth();
        return bends(entity)
                ? sway.bend(still, sway.shiftAt(entity.worldX() / tile, entity.worldY() / tile, still.getHeight()))
                : still;
    }

    private Point corner(InteractiveTileUseCase entity) {
        int margin = bends(entity) ? Sway.margin(sprites.image(entity.walkFrame()).getHeight()) : 0;
        return new Point(camera.toScreenX(entity.worldX()) - margin, camera.toScreenY(entity.worldY()));
    }
}
