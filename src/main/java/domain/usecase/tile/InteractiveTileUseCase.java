package domain.usecase.tile;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.Material;
import domain.model.game.Sprite;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;

/** A tile the player can interact with (for example, a tree that can be cut). */
public class InteractiveTileUseCase extends EntityUseCase {

    // After being hit, frames during which it cannot be hit again
    private static final int INVINCIBLE_FRAMES = 20;

    protected boolean destructible = false;

    /** Places it on the tile (col, row) of the map. */
    public InteractiveTileUseCase(Surroundings game, int col, int row) {
        super(game);
        worldX = game.dimensions().tileSize() * col;
        worldY = game.dimensions().tileSize() * row;
    }

    /** Its only picture, whatever happens. */
    protected void useImage(Sprite image) {
        look().useFramesForAllDirections(image, image);
    }

    /** @return true if it can still be broken; false for what is left of it */
    public boolean isDestructible() {
        return destructible;
    }

    /** @return true if the entity holds the right tool to break this tile */
    public boolean isCorrectItem(PlayerUseCase playerUseCase) {
        return false;
    }

    /** @return what it is made of: which tools break it, and how fast */
    public Material material() {
        return Material.WOOD;
    }

    /** It has just been broken, and what is left of it is already in its place. */
    public void broken() {
        // Nothing comes out of it by default
    }

    /** Plays the sound of being hit. */
    public void playSe() {
        // Silent by default
    }

    /** @return what it turns into when broken, or null if it cannot break */
    public InteractiveTileUseCase getDestroyedForm() {
        return null;
    }

    @Override
    public void update() {
        recovery().tick(INVINCIBLE_FRAMES);
    }
}
