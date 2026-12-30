package domain.contracts;

import domain.model.gateways.AudioPort;
import domain.model.gateways.GameEvents;
import domain.model.gateways.InputPort;
import domain.model.rules.TradeRules;
import domain.usecase.cutscene.CutscenePlayer;
import domain.usecase.input.InputDispatcher;
import domain.usecase.input.StateInput;
import domain.usecase.input.UiState;
import domain.usecase.settings.SettingsUseCase;
import domain.usecase.workshop.Workshop;

/**
 * Everything the keys and the mouse can reach. Only the {@link InputDispatcher}
 * sees it whole: it gives each screen's {@link StateInput} the parts it needs.
 */
public interface GameControls extends GameSession, PlayControls {

    /** @return what the screen shows: current screen, menus and cursors */
    UiState ui();

    /** @return music and sound effects */
    AudioPort audio();

    /** @return the keys and mouse events that are waiting */
    InputPort input();

    /** @return messages and dialogues */
    GameEvents events();

    /** @return volumes, full screen and window size */
    SettingsUseCase settings();

    /** @return where weapons are improved */
    Workshop workshop();

    /** @return the scene being played, if there is one */
    CutscenePlayer cutscene();

    /** @return prices and what can be bought or sold */
    TradeRules tradeRules();
}
