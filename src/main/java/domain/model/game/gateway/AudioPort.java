package domain.model.game.gateway;

import domain.model.game.SoundId;
import domain.model.game.Volume;

/**
 * Contract for playing sound. The game only knows this interface; how the
 * sound is produced (Java Sound clips, a library, silence in tests) is an
 * infrastructure detail.
 *
 * The audio only plays at the volumes it is given: the rules to change them
 * (limits, saving) belong to the game, not to this port.
 */
public interface AudioPort {

    /**
     * Plays a song in a loop, stopping the one that was playing.
     *
     * @param song the song, not null
     * @throws NullPointerException if song is null
     */
    void playMusic(SoundId song);

    /** Stops the current song. Does nothing if no song is playing. */
    void stopMusic();

    /**
     * Plays a short sound once.
     *
     * @param effect the sound, not null
     * @throws NullPointerException if effect is null
     */
    default void playSoundEffect(SoundId effect) {
        playSoundEffect(effect, new Volume(Volume.MAX));
    }

    /**
     * Plays a short sound once, quieter than the others.
     *
     * @param effect   the sound, not null
     * @param loudness part of the volume of the effects it plays at, not null; muted, nothing is played
     * @throws NullPointerException if an argument is null
     */
    void playSoundEffect(SoundId effect, Volume loudness);

    /**
     * Sets how loud the music plays, also the song playing now.
     * {@link Volume#isMuted() Muted} means nothing is heard.
     *
     * @param volume the new volume, not null
     * @throws NullPointerException if volume is null
     */
    void setMusicVolume(Volume volume);

    /**
     * Sets how loud the sound effects play from now on.
     * {@link Volume#isMuted() Muted} means nothing is heard.
     *
     * @param volume the new volume, not null
     * @throws NullPointerException if volume is null
     */
    void setSoundEffectVolume(Volume volume);
}
