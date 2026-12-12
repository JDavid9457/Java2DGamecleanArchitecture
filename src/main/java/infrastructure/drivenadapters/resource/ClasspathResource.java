package infrastructure.drivenadapters.resource;

import java.io.InputStream;
import java.util.Objects;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;

/**
 * Opens a file packaged with the game (images, maps, font, sounds), hands it
 * to a reader and always closes it. Every failure becomes a
 * {@link TechnicalException} that names the file.
 */
public final class ClasspathResource {

    /**
     * Turns the open stream of a resource into something the game uses.
     *
     * @param <T> what is read
     */
    @FunctionalInterface
    public interface Reader<T> {

        /**
         * @param stream the resource, open; the caller closes it
         * @return what was read
         * @throws Exception if the content cannot be read; a {@link RuntimeException}
         *                   passes through unchanged, any other one is wrapped
         */
        @SuppressWarnings("java:S112") // the readers wrap ImageIO, Font and AudioSystem, each with its own checked exceptions
        T read(InputStream stream) throws Exception;
    }

    /** The errors to raise for one kind of resource. */
    public record Errors(TechnicalErrorMessage notFound, TechnicalErrorMessage notReadable) {

        /** @throws NullPointerException if an argument is null */
        public Errors {
            Objects.requireNonNull(notFound, "notFound");
            Objects.requireNonNull(notReadable, "notReadable");
        }
    }

    private ClasspathResource() {
    }

    /**
     * @param path   absolute classpath path, for example "/res/maps/world01.txt"; not null
     * @param errors what to raise when it fails, not null
     * @param reader what to do with the content, not null
     * @param <T>    what is read
     * @return what the reader returned
     * @throws TechnicalException errors.notFound if there is no such resource,
     *                            errors.notReadable if reading it fails; a
     *                            TechnicalException from the reader passes through
     */
    public static <T> T read(String path, Errors errors, Reader<T> reader) {
        try (InputStream stream = open(path, errors.notFound())) {
            return reader.read(stream);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new TechnicalException(errors.notReadable(), path, e);
        }
    }

    private static InputStream open(String path, TechnicalErrorMessage notFound) {
        InputStream stream = ClasspathResource.class.getResourceAsStream(path);
        if (stream == null) {
            throw new TechnicalException(notFound, path);
        }
        return stream;
    }
}
