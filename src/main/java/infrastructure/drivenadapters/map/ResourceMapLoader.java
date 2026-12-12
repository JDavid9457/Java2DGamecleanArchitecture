package infrastructure.drivenadapters.map;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.game.GameMap;
import domain.model.gateways.MapLoader;

/** Reads maps packaged with the game, from /res/maps/&lt;name&gt;.txt on the classpath. */
public class ResourceMapLoader implements MapLoader {

    private static final String MAP_FOLDER = "/res/maps/";
    private static final String MAP_EXTENSION = ".txt";

    @Override
    public int[][] load(GameMap map, int columns, int rows) {
        Objects.requireNonNull(map, "map");
        String path = MAP_FOLDER + map.fileName() + MAP_EXTENSION;

        InputStream stream = getClass().getResourceAsStream(path);
        if (stream == null) {
            throw new TechnicalException(TechnicalErrorMessage.MAP_NOT_FOUND, path);
        }

        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return MapParser.parse(reader, columns, rows);
        } catch (IOException e) {
            throw new TechnicalException(TechnicalErrorMessage.MAP_NOT_READABLE, path, e);
        }
    }
}
