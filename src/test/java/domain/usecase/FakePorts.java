package domain.usecase;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.game.GameAction;
import domain.model.game.GameDimensions;
import domain.model.game.GameMap;
import domain.model.game.GameSettings;
import domain.model.game.Placement;
import domain.model.game.PointerEvent;
import domain.model.game.SoundId;
import domain.model.game.Volume;
import domain.model.game.WindowSize;
import domain.model.game.gateway.AudioPort;
import domain.model.game.gateway.ConfigRepository;
import domain.model.game.gateway.DisplayPort;
import domain.model.game.gateway.GameEvents;
import domain.model.game.gateway.InputPort;
import domain.model.map.gateway.MapLoader;
import domain.model.save.gateway.SaveGameRepository;
import domain.model.save.gateway.SaveThumbnails;
import domain.model.ports.GamePorts;
import domain.model.ports.SettingsPorts;
import domain.model.ports.StoragePorts;
import domain.model.save.SaveGame;
import domain.usecase.input.UiStateUseCase;
import infrastructure.drivenadapters.map.ResourceMapLoader;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/**
 * Test doubles of every port: the whole game runs in memory, without a window.
 * Public so that the tests of the adapters can build a real {@link GameContextUseCase}.
 * The state the doubles record is visible to the tests of this package only.
 */
public final class FakePorts {

    private FakePorts() {
    }

    /** @return a fresh set of doubles: silent audio, all-zero maps, no keys, default settings */
    public static GamePorts ports() {
        return new GamePorts(new Audio(), storage(), new Input(), new SettingsPorts(new Settings(), new Display(),
                new ResourceTextRepository()));
    }

    /** @return all-zero maps and saved games kept in memory */
    public static StoragePorts storage() {
        return new StoragePorts(new Maps(), new Saves(), new Thumbnails());
    }

    /**
     * @param dimensions sizes of the game, not null
     * @return a new game built on {@link #ports()}, in its initial state
     */
    public static GameContextUseCase game(GameDimensions dimensions) {
        return GameContextUseCase.create(dimensions, ports(), new UiStateUseCase(), new Events());
    }

    /** Remembers the sounds played and the volumes it was given. */
    public static final class Audio implements AudioPort {
        final List<SoundId> played = new ArrayList<>();
        Volume music = Volume.DEFAULT;
        Volume effects = Volume.DEFAULT;

        @Override
        public void playMusic(SoundId song) {
            played.add(song);
        }

        @Override
        public void stopMusic() {
            // Nothing to stop in memory
        }

        @Override
        public void playSoundEffect(SoundId effect, Volume loudness) {
            played.add(effect);
        }

        @Override
        public void setMusicVolume(Volume volume) {
            music = volume;
        }

        @Override
        public void setSoundEffectVolume(Volume volume) {
            effects = volume;
        }
    }

    /** Every map is all tile 0. */
    /** All-zero tiles; what is on each map comes from the real content files of the game. */
    public static final class Maps implements MapLoader {
        private static final ResourceMapLoader REAL = new ResourceMapLoader();
        // Big enough for everything the content files place
        private static final int SIZE = 160;

        @Override
        public int[][] load(GameMap map) {
            return new int[SIZE][SIZE];
        }

        @Override
        public List<Placement> placements(GameMap map) {
            return REAL.placements(map);
        }
    }

    /** Saved games kept in memory. */
    public static final class Saves implements SaveGameRepository {
        final Map<Integer, SaveGame> slots = new HashMap<>();
        boolean broken; // when true, saving fails as a full disk would

        @Override
        public boolean exists(int slot) {
            return slots.containsKey(slot);
        }

        @Override
        public Optional<SaveGame> load(int slot) {
            return Optional.ofNullable(slots.get(slot));
        }

        @Override
        public void save(int slot, SaveGame game) {
            if (broken) {
                throw new TechnicalException(TechnicalErrorMessage.SAVE_NOT_WRITTEN, "slot " + slot);
            }
            slots.put(slot, game);
        }
    }

    /** Remembers the slots whose picture was taken. */
    public static final class Thumbnails implements SaveThumbnails {
        final List<Integer> captured = new ArrayList<>();

        @Override
        public void capture(int slot) {
            captured.add(slot);
        }
    }

    /** Keys held and pressed, and mouse events, are set by the test. */
    public static final class Input implements InputPort {
        public final Set<GameAction> held = EnumSet.noneOf(GameAction.class);
        public final Queue<GameAction> pressed = new ArrayDeque<>();
        final Queue<PointerEvent> pointer = new ArrayDeque<>();

        @Override
        public boolean isHeld(GameAction action) {
            return held.contains(action);
        }

        @Override
        public GameAction pollPressed() {
            return pressed.poll();
        }

        @Override
        public PointerEvent pollPointer() {
            return pointer.poll();
        }
    }

    /** Settings kept in memory. */
    public static final class Settings implements ConfigRepository {
        GameSettings saved = GameSettings.DEFAULTS;

        @Override
        public GameSettings load() {
            return saved;
        }

        @Override
        public void save(GameSettings settings) {
            saved = settings;
        }
    }

    /** Remembers how the window was asked to look. */
    public static final class Display implements DisplayPort {
        boolean fullScreen;
        WindowSize windowSize;
        int shows;
        boolean closed;
        String title;

        @Override
        public void show(boolean fullScreen, WindowSize windowSize) {
            this.fullScreen = fullScreen;
            this.windowSize = windowSize;
            shows++;
        }

        @Override
        public void rename(String title) {
            this.title = title;
        }

        @Override
        public void close() {
            closed = true;
        }
    }

    /** Remembers what the world reported. */
    public static final class Events implements GameEvents {
        public final List<String> messages = new ArrayList<>();
        public final List<String> dialogues = new ArrayList<>();
        final List<String> notices = new ArrayList<>();
        public final List<SoundId> sounds = new ArrayList<>();
        boolean gameOver;

        @Override
        public void showMessage(String text) {
            messages.add(text);
        }

        @Override
        public void showDialogue(String text) {
            dialogues.add(text);
        }

        @Override
        public void showNotice(String text) {
            notices.add(text);
        }

        @Override
        public void playSound(SoundId sound) {
            sounds.add(sound);
        }

        @Override
        public void playSoundFrom(SoundId sound, double tiles) {
            if (!Volume.heardFrom(tiles).isMuted()) {
                sounds.add(sound);
            }
        }

        @Override
        public void gameOver() {
            gameOver = true;
        }

        @Override
        public void openTrade() {
            // Not checked by these tests
        }

    }
}
