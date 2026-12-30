package domain.usecase.input;

import java.util.Objects;

import domain.model.game.gateway.AudioPort;

/**
 * What the input of every screen works with.
 *
 * @param ui    menus, cursors and current screen, not null
 * @param audio the sounds of the menus, not null
 */
public record MenuDeskUseCase(UiStateUseCase ui, AudioPort audio) {

    /** @throws NullPointerException if ui or audio is null */
    public MenuDeskUseCase {
        Objects.requireNonNull(ui, "ui");
        Objects.requireNonNull(audio, "audio");
    }
}
