package domain.model.gateways;

import domain.model.game.SoundId;

/**
 * Contract for playing sound. The game only knows this interface; how the
 * sound is produced (Java Sound clips, a library, silence in tests) is an
 * infrastructure detail.
 *
 * Volumes go from 0 (muted) to GameSettings.MAX_VOLUME.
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
    void playSoundEffect(SoundId effect);

    /** @return current music volume, 0..MAX_VOLUME */
    int getMusicVolume();

    /** @return current sound effect volume, 0..MAX_VOLUME */
    int getSoundEffectVolume();

    /**
     * Raises or lowers the music volume, staying inside 0..MAX_VOLUME.
     *
     * @param delta how much to change it (usually +1 or -1)
     * @return true if the volume changed, false if it was already at the limit
     */
    boolean changeMusicVolume(int delta);

    /**
     * Raises or lowers the sound effect volume, staying inside 0..MAX_VOLUME.
     *
     * @param delta how much to change it (usually +1 or -1)
     * @return true if the volume changed, false if it was already at the limit
     */
    boolean changeSoundEffectVolume(int delta);

    /**
     * Sets both volumes at once (used when loading the saved settings).
     *
     * @param musicVolume       0..MAX_VOLUME
     * @param soundEffectVolume 0..MAX_VOLUME
     * @throws IllegalArgumentException if a volume is out of range
     */
    void setVolumes(int musicVolume, int soundEffectVolume);
}
