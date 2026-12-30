package domain.model.ports;

import java.util.Objects;

import domain.model.map.gateway.MapLoader;
import domain.model.save.gateway.SaveGameRepository;
import domain.model.save.gateway.SaveThumbnails;

/**
 * What the game reads and keeps on disk (or wherever the adapters decide):
 * the maps, the saved games and their pictures.
 *
 * @param maps  map files, not null
 * @param saves      saved games, not null
 * @param thumbnails the picture of each saved game, not null
 */
public record StoragePorts(MapLoader maps, SaveGameRepository saves, SaveThumbnails thumbnails) {

    /** @throws NullPointerException if an argument is null */
    public StoragePorts {
        Objects.requireNonNull(maps, "maps");
        Objects.requireNonNull(saves, "saves");
        Objects.requireNonNull(thumbnails, "thumbnails");
    }
}
