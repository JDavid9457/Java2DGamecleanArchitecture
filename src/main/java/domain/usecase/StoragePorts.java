package domain.usecase;

import java.util.Objects;

import domain.model.gateways.MapLoader;
import domain.model.gateways.SaveGameRepository;

/**
 * What the game reads and keeps on disk (or wherever the adapters decide):
 * the maps and the saved games.
 *
 * @param maps  map files, not null
 * @param saves saved games, not null
 */
public record StoragePorts(MapLoader maps, SaveGameRepository saves) {

    /** @throws NullPointerException if an argument is null */
    public StoragePorts {
        Objects.requireNonNull(maps, "maps");
        Objects.requireNonNull(saves, "saves");
    }
}
