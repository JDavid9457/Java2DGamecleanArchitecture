package infrastructure.drivenadapters.audio;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import domain.model.game.GameSettings;
import domain.model.game.SoundId;
import domain.model.game.WindowSize;
import domain.model.gateways.AudioPort;

/** Plays the game's .wav files with Java Sound (javax.sound.sampled). */
public class JavaSoundAudio implements AudioPort {

    private static final String SOUND_FOLDER = "/res/sound/";
    private static final String SOUND_EXTENSION = ".wav";
    private static final Map<SoundId, String> FILES = new EnumMap<>(SoundId.class);

    static {
        FILES.put(SoundId.MAIN_THEME, "BlueBoyAdventure");
        FILES.put(SoundId.COIN, "coin");
        FILES.put(SoundId.POWER_UP, "powerup");
        FILES.put(SoundId.UNLOCK, "unlock");
        FILES.put(SoundId.FANFARE, "fanfare");
        FILES.put(SoundId.HIT_MONSTER, "hitmonster");
        FILES.put(SoundId.RECEIVE_DAMAGE, "receivedamage");
        FILES.put(SoundId.SWING_WEAPON, "swingweapon");
        FILES.put(SoundId.LEVEL_UP, "levelup");
        FILES.put(SoundId.CURSOR, "cursor");
        FILES.put(SoundId.BURNING, "burning");
        FILES.put(SoundId.CUT_TREE, "cuttree");
        FILES.put(SoundId.GAME_OVER, "gameover");
        FILES.put(SoundId.STAIRS, "stairs");
    }

    private final SoundChannel music = new SoundChannel(GameSettings.DEFAULTS.musicVolume());
    private final SoundChannel effects = new SoundChannel(GameSettings.DEFAULTS.soundEffectVolume());

    @Override
    public void playMusic(SoundId song) {
        // Stop the current song first so two songs never loop at the same time
        music.stop();
        music.load(pathOf(song));
        music.play();
        music.loop();
    }

    @Override
    public void stopMusic() {
        music.stop();
    }

    @Override
    public void playSoundEffect(SoundId effect) {
        effects.load(pathOf(effect));
        effects.play();
    }

    @Override
    public int getMusicVolume() {
        return music.getVolume();
    }

    @Override
    public int getSoundEffectVolume() {
        return effects.getVolume();
    }

    @Override
    public boolean changeMusicVolume(int delta) {
        return changeVolume(music, delta);
    }

    @Override
    public boolean changeSoundEffectVolume(int delta) {
        return changeVolume(effects, delta);
    }

    @Override
    public void setVolumes(int musicVolume, int soundEffectVolume) {
        // GameSettings validates the range for us
        GameSettings valid = new GameSettings(false, WindowSize.DEFAULT, musicVolume, soundEffectVolume);
        music.setVolume(valid.musicVolume());
        effects.setVolume(valid.soundEffectVolume());
    }

    private static boolean changeVolume(SoundChannel channel, int delta) {
        int newVolume = channel.getVolume() + delta;
        if (!GameSettings.isValidVolume(newVolume)) {
            return false;
        }
        channel.setVolume(newVolume);
        return true;
    }

    private static String pathOf(SoundId sound) {
        Objects.requireNonNull(sound, "sound");
        return SOUND_FOLDER + FILES.get(sound) + SOUND_EXTENSION;
    }
}
