package domain.usecase.save;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import domain.model.exceptions.BusinessErrorMessage;
import domain.model.exceptions.BusinessException;
import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.save.gateway.SaveGameRepository;
import domain.model.save.gateway.SaveThumbnails;
import domain.model.save.SaveGame;
import domain.model.save.SaveSection;
import domain.model.save.gateway.Saveable;
import domain.model.save.SlotSummary;

/**
 * Saves the game in a slot and loads it back. It does not know what is
 * saved: it asks each {@link Saveable} part for its section, and gives each
 * one its section back on loading. It only adds the "meta" section (when it
 * was saved) and the format version.
 */
public class SaveGameUseCase {

    /** Version of the save format written now. */
    public static final int CURRENT_VERSION = 1;
    /** Slots go from 1 to this number. */
    public static final int SLOTS = 3;
    /** Section with data about the save itself. */
    public static final String META = "meta";
    /** In the meta section: when it was saved, as ISO date and time (2026-12-12T18:30:00). */
    public static final String SAVED_AT = "savedAt";

    private final SaveGameRepository repository;
    private final SaveThumbnails thumbnails;
    private final List<Saveable> parts;
    private final Clock clock;
    private int currentSlot = 1;
    // Whether some slot has a game: asked to the repository once, then kept up to date here
    private Boolean anySaved;

    /**
     * @param repository where the games are kept, not null
     * @param thumbnails takes the picture of each saved game, not null
     * @param parts      the parts of the game that are saved, not null, with unique keys; they
     *                   are loaded in this order, so a part can rely on the ones before it
     * @param clock      gives the time of each save, not null
     * @throws NullPointerException     if an argument or a part is null
     * @throws IllegalArgumentException if two parts have the same key, or a part uses "meta"
     */
    public SaveGameUseCase(SaveGameRepository repository, SaveThumbnails thumbnails, List<Saveable> parts,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.thumbnails = Objects.requireNonNull(thumbnails, "thumbnails");
        this.parts = List.copyOf(parts);
        this.clock = Objects.requireNonNull(clock, "clock");
        requireUniqueKeys(this.parts);
    }

    /**
     * @throws IllegalArgumentException if the slot is not 1..SLOTS
     */
    public boolean exists(int slot) {
        return repository.exists(requireSlot(slot));
    }

    /** @return true if at least one slot has a saved game (even a damaged one) */
    public boolean anySaved() {
        if (anySaved == null) {
            anySaved = false;
            for (int slot = 1; slot <= SLOTS; slot++) {
                anySaved |= repository.exists(slot);
            }
        }
        return anySaved;
    }

    /**
     * What the list of saved games shows, one entry per slot in order. A
     * slot that cannot be loaded is DAMAGED; nothing is thrown.
     */
    public List<SlotSummary> summaries() {
        List<SlotSummary> summaries = new ArrayList<>();
        for (int slot = 1; slot <= SLOTS; slot++) {
            summaries.add(summary(slot));
        }
        return summaries;
    }

    private SlotSummary summary(int slot) {
        try {
            Optional<SaveGame> saved = repository.load(slot);
            if (saved.isEmpty()) {
                return SlotSummary.free(slot);
            }
            return saved.get().version() > CURRENT_VERSION ? SlotSummary.damaged(slot)
                    : SlotSummariesUseCase.of(slot, saved.get());
        } catch (TechnicalException e) {
            return SlotSummary.damaged(slot);
        }
    }

    /** @return the slot the current game was last saved to or loaded from; 1 at first */
    public int currentSlot() {
        return currentSlot;
    }

    /**
     * Saves the current game in the slot, replacing what it had; it becomes
     * the current slot. Then a picture of the world is kept for the list.
     *
     * @throws IllegalArgumentException if the slot is not 1..SLOTS
     * @throws domain.model.exceptions.TechnicalException SAVE_NOT_WRITTEN if it cannot be saved
     */
    public void save(int slot) {
        requireSlot(slot);
        Map<String, SaveSection> sections = new LinkedHashMap<>();
        sections.put(META, new SaveSection().putString(SAVED_AT, LocalDateTime.now(clock).toString()));
        for (Saveable part : parts) {
            SaveSection section = new SaveSection();
            part.writeTo(section);
            sections.put(part.key(), section);
        }
        repository.save(slot, new SaveGame(CURRENT_VERSION, sections));
        currentSlot = slot;
        anySaved = true;
        thumbnails.capture(slot);
    }

    /**
     * Puts the game back as it was saved in the slot; it becomes the current slot.
     *
     * @return true if it was loaded, false if the slot is free (nothing changes)
     * @throws IllegalArgumentException if the slot is not 1..SLOTS
     * @throws BusinessException SAVE_FROM_NEWER_VERSION if a newer game saved it (nothing changes)
     * @throws TechnicalException SAVE_DAMAGED or SAVE_NOT_READ before anything changes; SAVE_DAMAGED
     *         also if a saved value is impossible (then the game may be half loaded: start a new one)
     */
    public boolean load(int slot) {
        Optional<SaveGame> saved = repository.load(requireSlot(slot));
        if (saved.isEmpty()) {
            return false;
        }
        SaveGame game = upgrade(saved.get());
        for (Saveable part : parts) {
            restore(part, game.section(part.key()), slot);
        }
        currentSlot = slot;
        return true;
    }

    // A value no game could have saved (a negative maximum life...) means the file is damaged
    private static void restore(Saveable part, SaveSection section, int slot) {
        try {
            part.readFrom(section);
        } catch (IllegalArgumentException e) {
            throw new TechnicalException(TechnicalErrorMessage.SAVE_DAMAGED, "slot " + slot + ", " + part.key(), e);
        }
    }

    // Saves of older versions are converted here, one version at a time, when there are any
    private static SaveGame upgrade(SaveGame game) {
        if (game.version() > CURRENT_VERSION) {
            throw new BusinessException(BusinessErrorMessage.SAVE_FROM_NEWER_VERSION);
        }
        return game;
    }

    private static int requireSlot(int slot) {
        if (slot < 1 || slot > SLOTS) {
            throw new IllegalArgumentException("slot must be 1.." + SLOTS + " but was " + slot);
        }
        return slot;
    }

    private static void requireUniqueKeys(List<Saveable> parts) {
        long unique = parts.stream().map(Saveable::key).distinct().count();
        boolean usesMeta = parts.stream().anyMatch(part -> META.equals(part.key()));
        if (unique != parts.size() || usesMeta) {
            throw new IllegalArgumentException("Each part needs its own key, other than \"" + META + "\"");
        }
    }
}
