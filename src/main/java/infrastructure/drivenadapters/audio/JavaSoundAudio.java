package infrastructure.drivenadapters.audio;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import domain.model.game.SoundId;
import domain.model.game.Volume;
import domain.model.game.gateway.AudioPort;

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
        FILES.put(SoundId.BLOCK, "chipwall");
        FILES.put(SoundId.PARRY, "parry");
        FILES.put(SoundId.CHAINSAW, "chainsaw");
        FILES.put(SoundId.GLASS, "glass");
        FILES.put(SoundId.GUNSHOT, "gunshot");
        FILES.put(SoundId.DRY_FIRE, "dryfire");
        FILES.put(SoundId.SILENCED_SHOT, "silencedshot");
        FILES.put(SoundId.RAIN, "rain");
        FILES.put(SoundId.SPLASH, "splash");
        FILES.put(SoundId.BITE, "bite");
        FILES.put(SoundId.BEEP, "beep");
        FILES.put(SoundId.EXPLOSION, "explosion");
        FILES.put(SoundId.ALARM, "alarm");
        FILES.put(SoundId.LASER, "laser");
        FILES.put(SoundId.SHOTGUN, "shotgun");
        FILES.put(SoundId.GULP, "gulp");
        FILES.put(SoundId.VOMIT, "vomit");
        FILES.put(SoundId.LIGHTER, "lighter");
        FILES.put(SoundId.CLANK, "clank");
        FILES.put(SoundId.ENGINE_START, "enginestart");
        FILES.put(SoundId.MOTOR, "motor");
        FILES.put(SoundId.CLUCK, "cluck");
        FILES.put(SoundId.HOWL, "howl");
        FILES.put(SoundId.WOOF, "woof");
        FILES.put(SoundId.MEOW, "meow");
        FILES.put(SoundId.MOO, "moo");
        FILES.put(SoundId.BAA, "baa");
        FILES.put(SoundId.JET, "jet");
        FILES.put(SoundId.MISSILE, "missile");
        FILES.put(SoundId.GROWL, "growl");
        FILES.put(SoundId.PLANE_FALL, "planefall");
        FILES.put(SoundId.PLANE_CRASH, "planecrash");
        FILES.put(SoundId.BICYCLE_BELL, "bicyclebell");
    }

    // Opening a sound takes longer than a whole frame: each channel works on its own thread, so the game never waits
    private final SoundChannel music = new SoundChannel(Volume.DEFAULT);
    private final SoundChannel effects = new SoundChannel(Volume.DEFAULT);
    private final SoundThread musicThread = new SoundThread("music");
    private final SoundThread effectsThread = new SoundThread("sound-effects");

    @Override
    public void playMusic(SoundId song) {
        String path = pathOf(song);
        musicThread.run(() -> {
            // Stop the current song first so two songs never loop at the same time
            music.stop();
            music.load(path);
            music.play();
            music.loop();
        });
    }

    @Override
    public void stopMusic() {
        musicThread.run(music::stop);
    }

    @Override
    public void playSoundEffect(SoundId effect, Volume loudness) {
        if (loudness.isMuted()) {
            return;
        }
        String path = pathOf(effect);
        effectsThread.runUnlessBusy(() -> {
            if (effects.isMuted()) {
                return; // Nothing would be heard: do not even load the file
            }
            effects.load(path, loudness);
            effects.play();
        });
    }

    @Override
    public void setMusicVolume(Volume volume) {
        Objects.requireNonNull(volume, "volume");
        musicThread.run(() -> music.setVolume(volume));
    }

    @Override
    public void setSoundEffectVolume(Volume volume) {
        Objects.requireNonNull(volume, "volume");
        effectsThread.run(() -> effects.setVolume(volume));
    }

    private static String pathOf(SoundId sound) {
        Objects.requireNonNull(sound, "sound");
        return SOUND_FOLDER + FILES.get(sound) + SOUND_EXTENSION;
    }
}
