package domain.usecase;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import domain.model.game.GameAction;
import domain.model.game.GameMap;
import domain.model.game.GameSettings;
import domain.model.game.SoundId;
import domain.model.game.WindowSize;
import domain.model.gateways.AudioPort;
import domain.model.gateways.ConfigRepository;
import domain.model.gateways.DisplayPort;
import domain.model.gateways.GameEvents;
import domain.model.gateways.InputPort;
import domain.model.gateways.MapLoader;

/** Test doubles of every port: the whole game runs in memory, without a window. */
final class FakePorts {

    private FakePorts() {
    }

    /** Remembers the sounds played; volumes go from 0 to 5. */
    static final class Audio implements AudioPort {
        final List<SoundId> played = new ArrayList<>();
        int music = 3;
        int effects = 3;

        @Override
        public void playMusic(SoundId song) {
            played.add(song);
        }

        @Override
        public void stopMusic() {
            // Nothing to stop in memory
        }

        @Override
        public void playSoundEffect(SoundId effect) {
            played.add(effect);
        }

        @Override
        public int getMusicVolume() {
            return music;
        }

        @Override
        public int getSoundEffectVolume() {
            return effects;
        }

        @Override
        public boolean changeMusicVolume(int delta) {
            music += delta;
            return true;
        }

        @Override
        public boolean changeSoundEffectVolume(int delta) {
            effects += delta;
            return true;
        }

        @Override
        public void setVolumes(int musicVolume, int soundEffectVolume) {
            music = musicVolume;
            effects = soundEffectVolume;
        }
    }

    /** Every map is all tile 0. */
    static final class Maps implements MapLoader {
        @Override
        public int[][] load(GameMap map, int columns, int rows) {
            return new int[columns][rows];
        }
    }

    /** Keys held and pressed are set by the test. */
    static final class Input implements InputPort {
        final Set<GameAction> held = EnumSet.noneOf(GameAction.class);
        final Queue<GameAction> pressed = new ArrayDeque<>();

        @Override
        public boolean isHeld(GameAction action) {
            return held.contains(action);
        }

        @Override
        public GameAction pollPressed() {
            return pressed.poll();
        }
    }

    /** Settings kept in memory. */
    static final class Settings implements ConfigRepository {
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
    static final class Display implements DisplayPort {
        boolean fullScreen;
        WindowSize windowSize;
        int shows;

        @Override
        public void show(boolean fullScreen, WindowSize windowSize) {
            this.fullScreen = fullScreen;
            this.windowSize = windowSize;
            shows++;
        }
    }

    /** Remembers what the world reported. */
    static final class Events implements GameEvents {
        final List<String> messages = new ArrayList<>();
        final List<String> dialogues = new ArrayList<>();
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
        public void playSound(SoundId sound) {
            // Not checked by these tests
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
