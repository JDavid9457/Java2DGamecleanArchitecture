package infrastructure.drivenadapters.audio;

import java.io.IOException;
import java.lang.System.Logger.Level;
import java.net.URL;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;

/**
 * Plays one audio file at a time with its own volume (one channel for the
 * music, another one for the sound effects).
 */
class SoundChannel {

    private static final System.Logger LOG = System.getLogger(SoundChannel.class.getName());

    // Gain in decibels for each volume step 0..5 (0 = practically muted)
    private static final float[] GAIN_BY_VOLUME = { -80f, -20f, -12f, -5f, 1f, 6f };

    private Clip clip;
    private FloatControl gain;
    private int volume;

    SoundChannel(int volume) {
        this.volume = volume;
    }

    int getVolume() {
        return volume;
    }

    void setVolume(int volume) {
        this.volume = volume;
        applyVolume();
    }

    /**
     * Loads the file; it is played with {@link #play()} or {@link #loop()}.
     * If it cannot be loaded the channel stays silent and the game goes on.
     */
    void load(String resourcePath) {
        clip = null;
        gain = null;
        try {
            Clip newClip = open(resourcePath);
            gain = (FloatControl) newClip.getControl(FloatControl.Type.MASTER_GAIN);
            clip = newClip;
            applyVolume();
        } catch (TechnicalException e) {
            // A missing sound is not worth stopping the game: log it and play nothing
            LOG.log(Level.WARNING, e.getMessage(), e.getCause());
        }
    }

    // Throws TechnicalException SOUND_NOT_LOADED if the file is missing, unsupported or no audio line is free
    private static Clip open(String resourcePath) {
        URL url = SoundChannel.class.getResource(resourcePath);
        if (url == null) {
            throw new TechnicalException(TechnicalErrorMessage.SOUND_NOT_LOADED, resourcePath + " (not found)");
        }
        try (AudioInputStream ais = AudioSystem.getAudioInputStream(url)) {
            Clip newClip = AudioSystem.getClip();
            newClip.open(ais);
            if (!newClip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                newClip.close();
                throw new TechnicalException(TechnicalErrorMessage.SOUND_NOT_LOADED, resourcePath + " (no volume control)");
            }
            closeWhenStopped(newClip);
            return newClip;
        } catch (UnsupportedAudioFileException | LineUnavailableException | IOException e) {
            throw new TechnicalException(TechnicalErrorMessage.SOUND_NOT_LOADED, resourcePath, e);
        }
    }

    // Release the audio line when the clip stops, so lines never run out
    private static void closeWhenStopped(Clip newClip) {
        newClip.addLineListener(event -> {
            if (event.getType() == LineEvent.Type.STOP) {
                event.getLine().close();
            }
        });
    }

    void play() {
        if (clip != null) {
            clip.start();
        }
    }

    void loop() {
        if (clip != null) {
            clip.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }

    void stop() {
        if (clip != null) {
            clip.stop();
        }
    }

    private void applyVolume() {
        if (gain != null && clip != null && clip.isOpen()) {
            gain.setValue(GAIN_BY_VOLUME[volume]);
        }
    }
}
