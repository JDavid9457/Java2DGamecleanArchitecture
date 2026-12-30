package infrastructure.drivenadapters.audio;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.System.Logger.Level;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.BooleanControl;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.game.Volume;
import infrastructure.drivenadapters.resource.ClasspathResource;

/**
 * Plays one audio file at a time with its own volume (one channel for the
 * music, another one for the sound effects).
 */
class SoundChannel {

    private static final System.Logger LOG = System.getLogger(SoundChannel.class.getName());

    // Decibels per factor of 10 in amplitude: full volume is 0 dB, half is about -6 dB
    private static final double DECIBELS_PER_DECADE = 20.0;
    private static final ClasspathResource.Errors ERRORS = new ClasspathResource.Errors(
            TechnicalErrorMessage.SOUND_NOT_FOUND, TechnicalErrorMessage.SOUND_NOT_LOADED);

    private Clip clip;
    private FloatControl gain;
    private BooleanControl mute;
    private Volume volume;
    // Of the sound playing now: part of the volume
    private Volume loudness = new Volume(Volume.MAX);

    SoundChannel(Volume volume) {
        this.volume = volume;
    }

    boolean isMuted() {
        return volume.isMuted();
    }

    /** Changes the volume, also of the sound playing now. */
    void setVolume(Volume volume) {
        this.volume = volume;
        applyVolume();
    }

    /**
     * Loads the file; it is played with {@link #play()} or {@link #loop()}.
     * If it cannot be loaded the channel stays silent and the game goes on.
     */
    void load(String resourcePath) {
        load(resourcePath, new Volume(Volume.MAX));
    }

    /** The same, but it sounds only at that part of the volume of the channel. */
    void load(String resourcePath, Volume loudness) {
        this.loudness = loudness;
        clip = null;
        gain = null;
        mute = null;
        try {
            Clip newClip = open(resourcePath);
            gain = (FloatControl) newClip.getControl(FloatControl.Type.MASTER_GAIN);
            mute = newClip.isControlSupported(BooleanControl.Type.MUTE)
                    ? (BooleanControl) newClip.getControl(BooleanControl.Type.MUTE)
                    : null;
            clip = newClip;
            applyVolume();
        } catch (TechnicalException e) {
            // A missing sound is not worth stopping the game: log it and play nothing
            LOG.log(Level.WARNING, e.getMessage(), e.getCause());
        }
    }

    // Throws TechnicalException SOUND_NOT_FOUND if the file is missing,
    // SOUND_NOT_LOADED if it is unsupported or no audio line is free
    private static Clip open(String resourcePath) {
        return ClasspathResource.read(resourcePath, ERRORS, stream -> openClip(resourcePath, stream));
    }

    // The clip copies the whole sound into memory, so the stream can be closed afterwards
    private static Clip openClip(String resourcePath, InputStream stream)
            throws UnsupportedAudioFileException, LineUnavailableException, IOException {
        // AudioSystem needs mark/reset to detect the format; a resource stream may not support it
        try (AudioInputStream ais = AudioSystem.getAudioInputStream(new BufferedInputStream(stream))) {
            Clip newClip = AudioSystem.getClip();
            newClip.open(ais);
            if (!newClip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                newClip.close();
                throw new TechnicalException(TechnicalErrorMessage.SOUND_NOT_LOADED, resourcePath + " (no volume control)");
            }
            closeWhenStopped(newClip);
            return newClip;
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
        if (gain == null || clip == null || !clip.isOpen()) {
            return;
        }
        if (mute != null) {
            mute.setValue(volume.isMuted());
        }
        gain.setValue(decibels(volume.fraction() * loudness.fraction(), gain));
    }

    // Each sound card accepts its own range of decibels: stay inside it,
    // and use the quietest one for silent (in case the card has no mute)
    private static float decibels(double fraction, FloatControl gain) {
        if (fraction <= 0) {
            return gain.getMinimum();
        }
        double wanted = DECIBELS_PER_DECADE * Math.log10(fraction);
        return (float) Math.clamp(wanted, gain.getMinimum(), gain.getMaximum());
    }
}
