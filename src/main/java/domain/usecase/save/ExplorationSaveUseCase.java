package domain.usecase.save;

import java.util.Base64;
import java.util.Objects;

import domain.model.exploration.ExploredMap;
import domain.model.save.SaveSection;
import domain.model.save.gateway.Saveable;
import domain.usecase.world.WorldUseCase;

/** What has been seen of each map. An older save, without it, starts with nothing seen. */
public class ExplorationSaveUseCase implements Saveable {

    private static final String KEY = "explored";
    private static final String MAP = "map";

    private final ExploredMap explored;

    /** @param explored what is saved, not null */
    public ExplorationSaveUseCase(ExploredMap explored) {
        this.explored = Objects.requireNonNull(explored, "explored");
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public void writeTo(SaveSection out) {
        out.putInt(WorldSaveUseCase.LAYOUT, WorldSaveUseCase.CURRENT_LAYOUT);
        for (int map = 0; map < WorldUseCase.MAX_MAPS; map++) {
            byte[] seen = explored.toBytes(map);
            if (seen.length > 0) {
                out.putString(MAP + map, Base64.getEncoder().encodeToString(seen));
            }
        }
    }

    @Override
    public void readFrom(SaveSection in) {
        explored.clear();
        if (!WorldSaveUseCase.isCurrentLayout(in)) {
            return;
        }
        for (int map = 0; map < WorldUseCase.MAX_MAPS; map++) {
            if (in.has(MAP + map)) {
                explored.restore(map, decode(in.getString(MAP + map, "")));
            }
        }
    }

    // Written by hand or damaged: as if nothing had been seen
    private static byte[] decode(String text) {
        try {
            return Base64.getDecoder().decode(text);
        } catch (IllegalArgumentException e) {
            return new byte[0];
        }
    }
}
