package domain.usecase.input;

import domain.model.gateways.AudioPort;
import domain.model.gateways.GameEvents;
import domain.model.gateways.InputPort;
import domain.model.rules.TradeRules;
import domain.usecase.item.ItemCatalog;
import domain.usecase.settings.SettingsUseCase;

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

    /** @return the maker of every kind of item, for what the merchant sells */
    ItemCatalog items();

    /** @return prices and what can be bought or sold */
    TradeRules tradeRules();
}
