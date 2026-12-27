package domain.usecase.tile;

import domain.usecase.entity.Entity;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;

/** A tile the player can interact with (for example, a tree that can be cut). */
public class InteractiveTile extends Entity {

    // After being hit, frames during which it cannot be hit again
    private static final int INVINCIBLE_FRAMES = 20;

    public boolean destructible = false;

    /** Places it on the tile (col, row) of the map. */
    public InteractiveTile(Surroundings game, int col, int row) {
        super(game);
        worldX = game.dimensions().tileSize() * col;
        worldY = game.dimensions().tileSize() * row;
    }

    /** @return true if the entity holds the right tool to break this tile */
    public boolean isCorrectItem(Player player) {
        return false;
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
