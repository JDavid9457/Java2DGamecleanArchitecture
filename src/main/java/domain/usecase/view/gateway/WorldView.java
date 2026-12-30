package domain.usecase.view.gateway;

import java.util.Optional;

import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.map.TileMapUseCase;
import domain.usecase.time.WeatherUseCase;
import domain.usecase.world.PathFinderUseCase;
import domain.usecase.world.WorldUseCase;

/**
 * What the renderers of the world draw.
 */
public interface WorldView extends GameView {

    /** @return everything that lives on the maps */
    WorldUseCase world();

    /** @return the ground */
    TileMapUseCase tileMap();

    /** @return the weather: clear or raining */
    WeatherUseCase weather();

    /** @return the last path found, drawn as a debug aid */
    PathFinderUseCase pathFinder();

    /** @return the robot the player could hack now with the phone, if there is one */
    Optional<EntityUseCase> robotToHack();

    /** @return the tile the player is pointing at to send a robot there, if they are */
    Optional<GridPoint> markedPlace();

    /** @return true if the player's flashlight is lit */
    boolean isFlashlightOn();
}
