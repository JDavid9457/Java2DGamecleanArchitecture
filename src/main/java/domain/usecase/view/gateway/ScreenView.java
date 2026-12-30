package domain.usecase.view.gateway;

import domain.model.exploration.ExploredMap;
import domain.model.quest.QuestLog;
import domain.model.rules.gateway.TradeRules;
import domain.model.vehicle.TruckState;
import domain.usecase.craft.CraftingUseCase;
import domain.usecase.cutscene.CutscenePlayerUseCase;
import domain.usecase.hack.HackingUseCase;
import domain.usecase.input.UiStateUseCase;
import domain.usecase.map.TileMapUseCase;
import domain.usecase.quest.StoryGuideUseCase;
import domain.usecase.save.SaveGameUseCase;
import domain.usecase.settings.SettingsUseCase;
import domain.usecase.time.WeatherUseCase;
import domain.usecase.workshop.WorkshopUseCase;
import domain.usecase.world.WorldUseCase;

/**
 * What the menus and the panels on the screen show.
 */
public interface ScreenView extends GameView {

    /** @return current screen, menus and cursors */
    UiStateUseCase ui();

    /** @return everything that lives on the maps */
    WorldUseCase world();

    /** @return the ground */
    TileMapUseCase tileMap();

    /** @return the weather: clear or raining */
    WeatherUseCase weather();

    /** @return what has been seen of the maps */
    ExploredMap explored();

    /** @return volumes, full screen and window size */
    SettingsUseCase settings();

    /** @return the saved games */
    SaveGameUseCase saves();

    /** @return the phone: the code being entered */
    HackingUseCase hacking();

    /** @return how far the story has gone */
    QuestLog quests();

    /** @return what the player has to do now, and where */
    StoryGuideUseCase guide();

    /** @return where weapons are improved */
    WorkshopUseCase workshop();

    /** @return where things are made */
    CraftingUseCase crafting();

    /** @return the scene being played, if there is one */
    CutscenePlayerUseCase cutscene();

    /** @return the prices */
    TradeRules tradeRules();

    /** @return how black the screen is while going through a door, 0 (nothing) to 255 */
    int transitionAlpha();

    /** @return what the truck has and where it was left, never null */
    TruckState truck();
}
