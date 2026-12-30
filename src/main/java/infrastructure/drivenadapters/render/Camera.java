package infrastructure.drivenadapters.render;

import domain.usecase.view.gateway.WorldView;
import domain.usecase.object.WorldObjectUseCase;

/**
 * The camera follows the player, who is always drawn in the middle of the
 * screen. Converts world coordinates into screen coordinates.
 */
public class Camera {

    private static final int BIGGEST_TILES = 2;

    private final WorldView game;

    public Camera(WorldView game) {
        this.game = game;
    }

    public int toScreenX(int worldX) {
        return worldX - game.player().worldX() + game.player().screenX;
    }

    public int toScreenY(int worldY) {
        return worldY - game.player().worldY() + game.player().screenY;
    }

    /** @return true if the entity is at least partly inside the screen (one tile of margin) */
    public boolean isVisible(WorldObjectUseCase entity) {
        // The biggest pictures start this far up and left of what is seen of them
        int margin = BIGGEST_TILES * game.dimensions().tileSize();
        return isVisible(entity.worldX(), entity.worldY())
                || isVisible(entity.worldX() + margin, entity.worldY() + margin);
    }

    /** @return true if a tile-sized thing at (worldX, worldY) is at least partly inside the screen */
    public boolean isVisible(int worldX, int worldY) {
        int left = game.player().worldX() - game.player().screenX;
        int right = game.player().worldX() + game.player().screenX;
        int top = game.player().worldY() - game.player().screenY;
        int bottom = game.player().worldY() + game.player().screenY;

        return worldX + game.dimensions().tileSize() > left
                && worldX - game.dimensions().tileSize() < right
                && worldY + game.dimensions().tileSize() > top
                && worldY - game.dimensions().tileSize() < bottom;
    }
}
