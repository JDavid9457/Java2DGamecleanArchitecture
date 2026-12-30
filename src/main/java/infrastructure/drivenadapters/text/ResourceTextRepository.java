package infrastructure.drivenadapters.text;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;
import java.util.stream.Collectors;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.text.gateway.TextRepository;
import domain.model.text.Language;
import domain.model.text.Phrasebook;
import infrastructure.drivenadapters.resource.ClasspathResource;

/** Reads the words of each language from its file, "/res/text/en.properties" (UTF-8). */
public class ResourceTextRepository implements TextRepository {

    private static final String FOLDER = "/res/text/";
    private static final String EXTENSION = ".properties";
    private static final ClasspathResource.Errors ERRORS = new ClasspathResource.Errors(
            TechnicalErrorMessage.TEXTS_NOT_FOUND, TechnicalErrorMessage.TEXTS_NOT_READABLE);

    @Override
    public Phrasebook load(Language language) {
        return new Phrasebook(read(FOLDER + language.code() + EXTENSION));
    }

    private static Map<String, String> read(String path) {
        return ClasspathResource.read(path, ERRORS, stream -> {
            Properties file = new Properties();
            file.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
            return file.stringPropertyNames().stream().collect(Collectors.toMap(Function.identity(), file::getProperty));
        });
    }
}
