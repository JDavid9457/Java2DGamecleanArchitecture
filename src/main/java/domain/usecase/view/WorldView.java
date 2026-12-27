package domain.usecase.view;

import java.util.Optional;

import domain.usecase.entity.Entity;
import domain.usecase.map.TileMap;
import domain.usecase.time.Weather;
import domain.usecase.world.PathFinder;
import domain.usecase.world.World;

/**
 * What the renderers of the world draw.
 */
public interface WorldView extends GameView {

    /** @return everything that lives on the maps */
    World world();

    /** @return the ground */
    TileMap tileMap();

    /** @return the weather: clear or raining */
    Weather weather();

    /** @return the last path found, drawn as a debug aid */
    PathFinder pathFinder();

    /** @return the robot the player could hack now with the phone, if there is one */
    Optional<Entity> robotToHack();

    /** @return true if the player's flashlight is lit */
    boolean isFlashlightOn();
}
