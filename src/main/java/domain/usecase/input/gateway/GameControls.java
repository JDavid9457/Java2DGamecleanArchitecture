package domain.usecase.input.gateway;

import domain.model.game.gateway.AudioPort;
import domain.model.game.gateway.GameEvents;
import domain.model.game.gateway.InputPort;
import domain.model.rules.gateway.TradeRules;
import domain.usecase.craft.CraftingUseCase;
import domain.usecase.cutscene.CutscenePlayerUseCase;
import domain.usecase.input.InputDispatcherUseCase;
import domain.usecase.input.StateInputUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.settings.SettingsUseCase;
import domain.usecase.workshop.WorkshopUseCase;

/**
 * Everything the keys and the mouse can reach. Only the {@link InputDispatcherUseCase}
 * sees it whole: it gives each screen's {@link StateInputUseCase} the parts it needs.
 */
public interface GameControls extends GameSession, PlayControls {

    /** @return what the screen shows: current screen, menus and cursors */
    UiStateUseCase ui();

    /** @return music and sound effects */
    AudioPort audio();

    /** @return the keys and mouse events that are waiting */
    InputPort input();

    /** @return messages and dialogues */
    GameEvents events();

    /** @return volumes, full screen and window size */
    SettingsUseCase settings();

    /** @return where weapons are improved */
    WorkshopUseCase workshop();

    /** @return where things are made */
    CraftingUseCase crafting();

    /** @return the scene being played, if there is one */
    CutscenePlayerUseCase cutscene();

    /** @return prices and what can be bought or sold */
    TradeRules tradeRules();
}
