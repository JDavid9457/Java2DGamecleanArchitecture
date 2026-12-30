package domain.model.ports;

import java.util.Objects;

import domain.model.game.gateway.ConfigRepository;
import domain.model.game.gateway.DisplayPort;
import domain.model.text.gateway.TextRepository;

/**
 * Where the settings are kept and the window they are applied to.
 *
 * @param saved   saved settings, not null
 * @param display the game window, not null
 * @param texts   the words of each language, not null
 */
public record SettingsPorts(ConfigRepository saved, DisplayPort display, TextRepository texts) {

    /** @throws NullPointerException if an argument is null */
    public SettingsPorts {
        Objects.requireNonNull(saved, "saved");
        Objects.requireNonNull(display, "display");
        Objects.requireNonNull(texts, "texts");
    }
}
