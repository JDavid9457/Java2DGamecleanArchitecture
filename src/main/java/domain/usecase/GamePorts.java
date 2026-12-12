package domain.usecase;

import java.util.Objects;

import domain.model.gateways.AudioPort;
import domain.model.gateways.InputPort;
import domain.model.gateways.MapLoader;

/**
 * The outside world the game talks to, through its contracts.
 *
 * @param audio    sounds and music, not null
 * @param maps     map files, not null
 * @param input    keyboard, not null
 * @param settings saved settings and the game window, not null
 */
public record GamePorts(AudioPort audio, MapLoader maps, InputPort input, SettingsPorts settings) {

    /** @throws NullPointerException if an argument is null */
    public GamePorts {
        Objects.requireNonNull(audio, "audio");
        Objects.requireNonNull(maps, "maps");
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(settings, "settings");
    }
}
