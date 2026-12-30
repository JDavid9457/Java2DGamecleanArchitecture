package domain.model.ports;

import java.util.Objects;

import domain.model.game.gateway.AudioPort;
import domain.model.game.gateway.InputPort;

/**
 * The outside world the game talks to, through its contracts.
 *
 * @param audio    sounds and music, not null
 * @param storage  maps and saved games, not null
 * @param input    keyboard, not null
 * @param settings saved settings and the game window, not null
 */
public record GamePorts(AudioPort audio, StoragePorts storage, InputPort input, SettingsPorts settings) {

    /** @throws NullPointerException if an argument is null */
    public GamePorts {
        Objects.requireNonNull(audio, "audio");
        Objects.requireNonNull(storage, "storage");
        Objects.requireNonNull(input, "input");
        Objects.requireNonNull(settings, "settings");
    }
}
