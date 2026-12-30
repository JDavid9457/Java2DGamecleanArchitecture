package domain.usecase.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import domain.model.exceptions.BusinessErrorMessage;
import domain.model.exceptions.BusinessException;
import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.save.SaveGame;
import domain.model.save.SaveSection;
import domain.model.save.gateway.Saveable;
import domain.model.save.SlotSummary;

class SaveGameUseCaseTest {

    /** A part that keeps one number. */
    private static final class Counter implements Saveable {
        private final String key;
        int value;

        Counter(String key, int value) {
            this.key = key;
            this.value = value;
        }

        @Override
        public String key() {
            return key;
        }

        @Override
        public void writeTo(SaveSection out) {
            out.putInt("value", value);
        }

        @Override
        public void readFrom(SaveSection in) {
            value = in.getInt("value", -1);
            if (value < -1) {
                throw new IllegalArgumentException("impossible value");
            }
        }
    }

    private static final Clock NOON = Clock.fixed(Instant.parse("2026-12-12T12:00:00Z"), ZoneOffset.UTC);

    private final MemorySaveGames repository = new MemorySaveGames();
    private final Counter coins = new Counter("coins", 15);
    private final Counter keys = new Counter("keys", 2);
    private final List<Integer> pictures = new ArrayList<>();
    private final SaveGameUseCase saves = new SaveGameUseCase(repository, pictures::add, List.of(coins, keys), NOON);

    @Test
    void eachPartGetsItsOwnSectionBack() {
        saves.save(1);
        coins.value = 0;
        keys.value = 0;

        assertTrue(saves.load(1));

        assertEquals(15, coins.value);
        assertEquals(2, keys.value);
    }

    @Test
    void theSaveHasTheVersionAndWhenItWasSaved() {
        saves.save(2);

        SaveGame saved = repository.slots.get(2);
        assertEquals(SaveGameUseCase.CURRENT_VERSION, saved.version());
        assertEquals("2026-12-12T12:00", saved.section(SaveGameUseCase.META).getString(SaveGameUseCase.SAVED_AT, ""));
        assertTrue(saves.exists(2));
        assertFalse(saves.exists(3));
    }

    @Test
    void aFreeSlotLoadsNothing() {
        assertFalse(saves.load(3));
        assertEquals(15, coins.value);
    }

    // A part added after the game was saved gets an empty section and uses its defaults
    @Test
    void aPartMissingFromAnOlderSaveUsesItsDefaults() {
        repository.save(1, new SaveGame(1, Map.of("coins", new SaveSection().putInt("value", 40))));

        saves.load(1);

        assertEquals(40, coins.value);
        assertEquals(-1, keys.value);
    }

    @Test
    void aSaveFromANewerGameIsNotLoaded() {
        repository.save(1, new SaveGame(SaveGameUseCase.CURRENT_VERSION + 1, Map.of()));

        BusinessException error = assertThrows(BusinessException.class, () -> saves.load(1));

        assertEquals(BusinessErrorMessage.SAVE_FROM_NEWER_VERSION, error.error());
        assertEquals(15, coins.value);
    }

    @Test
    void anImpossibleValueMeansTheSaveIsDamaged() {
        repository.save(1, new SaveGame(1, Map.of("coins", new SaveSection().putInt("value", -50))));

        TechnicalException error = assertThrows(TechnicalException.class, () -> saves.load(1));

        assertEquals(TechnicalErrorMessage.SAVE_DAMAGED, error.error());
    }

    @Test
    void contractRejectsBadSlotsAndKeys() {
        assertThrows(IllegalArgumentException.class, () -> saves.save(0));
        assertThrows(IllegalArgumentException.class, () -> saves.load(SaveGameUseCase.SLOTS + 1));
        List<Saveable> twice = List.of(coins, new Counter("coins", 1));
        assertThrows(IllegalArgumentException.class, () -> new SaveGameUseCase(repository, slot -> { }, twice, NOON));
        List<Saveable> meta = List.of(new Counter(SaveGameUseCase.META, 1));
        assertThrows(IllegalArgumentException.class, () -> new SaveGameUseCase(repository, slot -> { }, meta, NOON));
        assertThrows(NullPointerException.class, () -> new SaveGameUseCase(null, slot -> { }, List.of(), NOON));
    }

    @Test
    void afterSavingThePictureIsTakenAndThereAreSavedGames() {
        assertFalse(saves.anySaved());

        saves.save(3);

        assertEquals(List.of(3), pictures);
        assertTrue(saves.anySaved());
    }

    @Test
    void theSummariesSayWhatEachSlotHas() {
        SaveSection player = new SaveSection().putInt(PlayerSaveUseCase.LEVEL, 4);
        SaveSection world = new SaveSection().putInt(WorldSaveUseCase.MAP, 1);
        SaveSection time = new SaveSection().putInt(PlayTimeUseCase.SECONDS, 3909);
        SaveSection meta = new SaveSection().putString(SaveGameUseCase.SAVED_AT, "2026-12-12T18:30");
        repository.save(1, new SaveGame(1, Map.of(PlayerSaveUseCase.KEY, player, WorldSaveUseCase.KEY, world,
                PlayTimeUseCase.KEY, time,
                SaveGameUseCase.META, meta)));
        repository.save(3, new SaveGame(SaveGameUseCase.CURRENT_VERSION + 1, Map.of()));

        List<SlotSummary> summaries = saves.summaries();

        assertEquals(new SlotSummary(1, SlotSummary.Status.SAVED, "2026-12-12T18:30", 3909, 4, 1), summaries.get(0));
        assertEquals(SlotSummary.free(2), summaries.get(1));
        assertEquals(SlotSummary.damaged(3), summaries.get(2));
    }

    @Test
    void aSlotThatCannotBeReadIsDamagedInTheList() {
        SaveGameUseCase broken = new SaveGameUseCase(new MemorySaveGames() {
            @Override
            public Optional<SaveGame> load(int slot) {
                throw new TechnicalException(TechnicalErrorMessage.SAVE_DAMAGED, "slot " + slot);
            }
        }, pictures::add, List.of(coins), NOON);

        assertEquals(SlotSummary.Status.DAMAGED, broken.summaries().get(0).status());
    }
}
