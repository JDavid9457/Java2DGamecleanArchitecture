package infrastructure.drivenadapters.map;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.game.GameMap;
import domain.model.gateways.MapLoader;
import infrastructure.drivenadapters.resource.ClasspathResource;

/** Reads maps packaged with the game, from /res/maps/&lt;name&gt;.txt on the classpath. */
public class ResourceMapLoader implements MapLoader {

    private static final String MAP_FOLDER = "/res/maps/";
    private static final String MAP_EXTENSION = ".txt";
    private static final ClasspathResource.Errors ERRORS = new ClasspathResource.Errors(
            TechnicalErrorMessage.MAP_NOT_FOUND, TechnicalErrorMessage.MAP_NOT_READABLE);

    @Override
    public int[][] load(GameMap map, int columns, int rows) {
        Objects.requireNonNull(map, "map");
        String path = MAP_FOLDER + map.fileName() + MAP_EXTENSION;
        // ClasspathResource closes the stream, and with it the reader on top
        return ClasspathResource.read(path, ERRORS,
                stream -> MapParser.parse(new InputStreamReader(stream, StandardCharsets.UTF_8), columns, rows));
    }
}
