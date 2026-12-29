package domain.usecase.tile;

import domain.model.game.Material;
import domain.model.game.Sprite;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;

/** A tile the player can interact with (for example, a tree that can be cut). */
public class InteractiveTile extends Entity {

    // After being hit, frames during which it cannot be hit again
    private static final int INVINCIBLE_FRAMES = 20;

    protected boolean destructible = false;

    /** Places it on the tile (col, row) of the map. */
    public InteractiveTile(Surroundings game, int col, int row) {
        super(game);
        worldX = game.dimensions().tileSize() * col;
        worldY = game.dimensions().tileSize() * row;
    }

    /** Its only picture, whatever happens. */
    protected void useImage(Sprite image) {
        useFramesForAllDirections(image, image);
    }

    /** @return true if it can still be broken; false for what is left of it */
    public boolean isDestructible() {
        return destructible;
    }

    /** @return true if the entity holds the right tool to break this tile */
    public boolean isCorrectItem(Player player) {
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
    public InteractiveTile getDestroyedForm() {
        return null;
    }

    @Override
    public void update() {
        if (invincible) {
            invincibleCounter++;
            if (invincibleCounter > INVINCIBLE_FRAMES) {
                invincible = false;
                invincibleCounter = 0;
            }
        }
    }
}
