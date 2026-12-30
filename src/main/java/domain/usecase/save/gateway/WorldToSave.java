package domain.usecase.save.gateway;

import domain.model.game.GameDimensions;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.map.TileMapUseCase;
import domain.usecase.world.WorldUseCase;

/**
 * The parts of the game that are written to a saved game and put back when it is loaded.
 */
public interface WorldToSave {

    /** @return sizes of the tiles: positions are saved by column and row */
    GameDimensions dimensions();

    /** @return everything that lives on the maps */
    WorldUseCase world();

    /** @return the ground, to check that nobody comes back inside a wall */
    TileMapUseCase tileMap();

    /** @return the player */
    PlayerUseCase player();

    /** Puts every item, NPC, monster and tree where a new game has them. */
    void placeAllEntities();
}
