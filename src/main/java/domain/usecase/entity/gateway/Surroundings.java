package domain.usecase.entity.gateway;

import domain.model.craft.Bench;
import domain.model.errand.ErrandLog;
import domain.model.exploration.ExploredMap;
import domain.model.game.GameDimensions;
import domain.model.game.SoundId;
import domain.model.game.TileLocation;
import domain.model.game.gateway.GameEvents;
import domain.model.quest.QuestLog;
import domain.model.vehicle.TruckState;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.entity.TraderUseCase;
import domain.usecase.map.TileMapUseCase;
import domain.usecase.world.CollisionCheckerUseCase;
import domain.usecase.world.PathFinderUseCase;
import domain.usecase.world.WorldUseCase;

/**
 * What a character, projectile or tile can see of the game: the place it
 * lives in, and nothing of menus, settings or saved games.
 */
public interface Surroundings {

    /** @return sizes of the tiles and of the screen */
    GameDimensions dimensions();

    /** @return everything that lives on the maps */
    WorldUseCase world();

    /** @return the ground: which tiles are solid or water */
    TileMapUseCase tileMap();

    /** @return what blocks the way or is touched */
    CollisionCheckerUseCase collisionChecker();

    /** @return the shortest ways through the current map */
    PathFinderUseCase pathFinder();

    /** @return what has been seen of the maps */
    ExploredMap explored();

    /** @return what the player has been asked to do */
    ErrandLog errands();

    /** @return how far the story has gone */
    QuestLog quests();

    /** @return where to report what happens */
    GameEvents events();

    /** @return the player */
    PlayerUseCase player();

    /** @return how the old truck is, never null */
    TruckState truck();

    /** @return true if it is night (or dark enough) where the player is: indoors it never is */
    boolean isDarkHere();

    /** @return true if the player's flashlight is lit: it is dark and they carry one */
    boolean isFlashlightOn();

    /**
     * The screen goes dark and the player appears in another place.
     *
     * @param place where, not null
     * @param sound how it sounds, not null
     */
    void takePlayerTo(TileLocation place, SoundId sound);

    /**
     * Opens the trade screen.
     *
     * @param merchant who sells, not null
     */
    void openTradeWith(TraderUseCase merchant);

    /**
     * Opens the screen where things are made.
     *
     * @param bench whose, not null
     */
    void openCrafting(Bench bench);
}
