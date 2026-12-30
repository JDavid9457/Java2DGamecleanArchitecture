package domain.usecase.view;

import domain.model.exploration.ExploredMap;
import domain.model.quest.QuestLog;
import domain.model.rules.TradeRules;
import domain.usecase.cutscene.CutscenePlayer;
import domain.usecase.hack.Hacking;
import domain.usecase.input.UiState;
import domain.usecase.map.TileMap;
import domain.usecase.quest.StoryGuide;
import domain.usecase.save.SaveGameUseCase;
import domain.usecase.settings.SettingsUseCase;
import domain.usecase.time.Weather;
import domain.usecase.workshop.Workshop;
import domain.usecase.world.World;

/**
 * What the menus and the panels on the screen show.
 */
public interface ScreenView extends GameView {

    /** @return current screen, menus and cursors */
    UiState ui();

    /** @return everything that lives on the maps */
    World world();

    /** @return the ground */
    TileMap tileMap();

    /** @return the weather: clear or raining */
    Weather weather();

    /** @return what has been seen of the maps */
    ExploredMap explored();

    /** @return volumes, full screen and window size */
    SettingsUseCase settings();

    /** @return the saved games */
    SaveGameUseCase saves();

    /** @return the phone: the code being entered */
    Hacking hacking();

    /** @return how far the story has gone */
    QuestLog quests();

    /** @return what the player has to do now, and where */
    StoryGuide guide();

    /** @return where weapons are improved */
    Workshop workshop();

    /** @return the scene being played, if there is one */
    CutscenePlayer cutscene();

    /** @return the prices */
    TradeRules tradeRules();

    /** @return how black the screen is while going through a door, 0 (nothing) to 255 */
    int transitionAlpha();
}
