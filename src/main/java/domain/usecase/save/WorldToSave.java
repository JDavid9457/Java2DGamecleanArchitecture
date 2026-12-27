package domain.usecase.save;

import domain.model.game.GameDimensions;
import domain.usecase.entity.Player;
import domain.usecase.map.TileMap;
import domain.usecase.world.World;

/**
 * The parts of the game that are written to a saved game and put back when it is loaded.
 */
public interface WorldToSave {

    /** @return sizes of the tiles: positions are saved by column and row */
    GameDimensions dimensions();

    /** @return everything that lives on the maps */
    World world();

    /** @return the ground, to check that nobody comes back inside a wall */
    TileMap tileMap();

    /** @return the player */
    Player player();

    /** Puts every item, NPC, monster and tree where a new game has them. */
    void placeAllEntities();
}
