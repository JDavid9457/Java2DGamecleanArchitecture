package domain.usecase.ports;

import java.util.Objects;

import domain.model.gateways.ConfigRepository;
import domain.model.gateways.DisplayPort;

/**
 * Where the settings are kept and the window they are applied to.
 *
 * @param saved   saved settings, not null
 * @param display the game window, not null
 */
public record SettingsPorts(ConfigRepository saved, DisplayPort display) {

    /** @throws NullPointerException if an argument is null */
    public SettingsPorts {
        Objects.requireNonNull(saved, "saved");
        Objects.requireNonNull(display, "display");
    }
}
