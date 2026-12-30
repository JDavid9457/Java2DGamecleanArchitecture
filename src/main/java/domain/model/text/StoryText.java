package domain.model.text;

import domain.model.quest.QuestStep;
import domain.model.text.gateway.WordingRepository;

/**
 * The words of the story: the opening scene, Don Rogelio and what has to be
 * done. As in {@link GameText}, the words are in the file of each language.
 * Each page of a dialogue has at most four lines of some 40 letters.
 */
public enum StoryText implements WordingRepository {

    // ------------------------------------------------------------------
    // Opening scene
    // ------------------------------------------------------------------
    SCENE_CABIN,
    SCENE_WINDOW,
    SCENE_IMPACT,
    SCENE_WITNESS,
    SCENE_BICYCLE,
    SCENE_DAYS_LATER,
    SCENE_KEYS,

    // ------------------------------------------------------------------
    // Don Rogelio
    // ------------------------------------------------------------------
    ROGELIO,
    ROGELIO_DIALOGUES,

    WELCOME,
    WATER_REMINDER,
    CANTEEN_FULL,
    WATER_THANKS,
    WIRE_REMINDER,
    WIRE_THANKS,
    WOOD_REMINDER,
    WOOD_THANKS,
    MINE_REMINDER,
    MINE_THANKS,
    ROBOT_REMINDER,
    ROBOT_JOINED,
    DATA_CENTER_REMINDER,
    PANELS_PLAN,
    GUN_REMINDER,
    GUN_TAKEN,
    PANEL_REMINDER,
    PANEL_THANKS,
    CARRY_REMINDER,
    THIEF_REMINDER,

    // ------------------------------------------------------------------
    // The camp of the soldiers
    // ------------------------------------------------------------------
    RECRUIT,
    SOLAR_ARRAY,
    SOLAR_ARRAY_DIALOGUES,
    PANEL_GUARDED,
    PANEL_NO_ROOM,
    PANEL_TAKEN,
    ARMY_TENT,
    ARMY_TENT_DIALOGUES,
    BASE_HANGAR,
    BASE_HANGAR_DIALOGUES,
    BASE_TOWER,
    BASE_TOWER_DIALOGUES,
    BASE_HELICOPTER,
    BASE_HELICOPTER_DIALOGUES,

    // ------------------------------------------------------------------
    // The thief of the panel
    // ------------------------------------------------------------------
    THIEF,
    THIEF_TAUNT,
    PANEL_STOLEN,
    PANEL_SAFE,

    // ------------------------------------------------------------------
    // The hidden laboratory
    // ------------------------------------------------------------------
    GROUND_GIVES_WAY,
    LAB_LANDING,
    LAB_LOG,
    LAB_LOG_DIALOGUES,
    LAB_DIARY,
    LAB_DIARY_DIALOGUES,
    LAB_CONSOLE,
    LAB_CONSOLE_DIALOGUES,
    LAB_UNLOCKED,
    LAB_DOOR,
    LAB_DOOR_DIALOGUES,
    LAB_DOOR_OPEN,
    LAB_ESCAPED,
    SINKHOLE,
    SINKHOLE_DIALOGUES,

    // ------------------------------------------------------------------
    // The intelligence starts again
    // ------------------------------------------------------------------
    PANEL_RACK,
    PANEL_RACK_DIALOGUES,
    PANEL_RACK_ONE,
    PANEL_CONNECTED,
    COFFEE_MACHINE,
    COFFEE_MACHINE_DIALOGUES,
    COFFEE_UNPLUGGED,
    COFFEE_MACHINE_OFF,
    VEGA_NO_POWER,
    VEGA_STILL_NO_POWER,
    VEGA_WAKES,
    VEGA_CHAT,
    VEGA_REMINDER,
    ROGELIO_VEGA_AWAKE,
    IRENE_VEGA_AWAKE,
    TOMAS_VEGA_AWAKE,
    SARA_VEGA_AWAKE,

    // ------------------------------------------------------------------
    // The animals with a collar
    // ------------------------------------------------------------------
    VEGA_TRANSLATOR,
    VEGA_COLLARS,
    VEGA_FAREWELL,
    COLLARS_PROGRESS,
    SIESTA,
    SIESTA_ASKS,
    SIESTA_HINT,
    BIT,
    BIT_ASKS,
    BIT_THANKS,
    BIT_HINT,
    MIGA,
    MIGA_ASKS,
    MIGA_THANKS,
    MIGA_HINT,
    BIGOTES,
    BIGOTES_ASKS,
    BIGOTES_HINT,
    SARDINA,
    SARDINA_ASKS,
    SARDINA_THANKS,
    SARDINA_HINT,
    DUNA,
    DUNA_ASKS,
    DUNA_HINT,
    PEPITA,
    PEPITA_ASKS,
    PEPITA_THANKS,
    PEPITA_HINT,
    TUERCA,
    TUERCA_ASKS,
    TUERCA_THANKS,
    TUERCA_HINT,
    COLMILLO,
    COLMILLO_ASKS,
    COLMILLO_THANKS,
    COLMILLO_HINT,

    // ------------------------------------------------------------------
    // The data center
    // ------------------------------------------------------------------
    ASSESSMENT,

    // ------------------------------------------------------------------
    // Things
    // ------------------------------------------------------------------
    WRECK,
    WRECK_DIALOGUES,
    COPPER_WIRE,
    COPPER_WIRE_DESCRIPTION,
    SOLAR_PANEL,
    SOLAR_PANEL_DESCRIPTION,
    WOOD,
    WOOD_DESCRIPTION,
    STONES,
    GOLD,
    BARE_HANDS,
    BARE_HANDS_DESCRIPTION,
    NOTHING_TO_FIGHT_WITH,
    NO_SHIELD,
    NO_SHIELD_DESCRIPTION,

    // ------------------------------------------------------------------
    // What to do now
    // ------------------------------------------------------------------
    BACK_TO_ROGELIO,
    OBJECTIVE_WAKE_UP,
    OBJECTIVE_FILL_CANTEEN,
    OBJECTIVE_BRING_WATER,
    OBJECTIVE_SALVAGE_WIRE,
    OBJECTIVE_CHOP_WOOD,
    OBJECTIVE_MINE_CONDUCTORS,
    OBJECTIVE_HACK_ROBOT,
    OBJECTIVE_ASSESS_DATA_CENTER,
    OBJECTIVE_TELL_ROGELIO,
    OBJECTIVE_TAKE_GUN,
    OBJECTIVE_TAKE_PANEL,
    OBJECTIVE_CARRY_PANEL,
    OBJECTIVE_CATCH_THIEF,
    OBJECTIVE_REACH_VEGA,
    OBJECTIVE_UNLOCK_LAB,
    OBJECTIVE_LEAVE_LAB,
    OBJECTIVE_CONNECT_PANEL,
    OBJECTIVE_CHECK_VEGA,
    OBJECTIVE_UNPLUG_COFFEE,
    OBJECTIVE_WAKE_VEGA,
    OBJECTIVE_INSTALL_TRANSLATOR,
    OBJECTIVE_MEET_ANIMALS,
    OBJECTIVE_REPORT_VEGA;

    /**
     * @param step not null
     * @return what to do in that step, in a few words; empty when it is all done
     */
    public static String objective(QuestStep step) {
        return switch (step) {
            case WAKE_UP -> OBJECTIVE_WAKE_UP.text();
            case FILL_CANTEEN -> OBJECTIVE_FILL_CANTEEN.text();
            case BRING_WATER -> OBJECTIVE_BRING_WATER.text();
            case SALVAGE_WIRE -> OBJECTIVE_SALVAGE_WIRE.text();
            case CHOP_WOOD -> OBJECTIVE_CHOP_WOOD.text();
            case MINE_CONDUCTORS -> OBJECTIVE_MINE_CONDUCTORS.text();
            case HACK_ROBOT -> OBJECTIVE_HACK_ROBOT.text();
            case ASSESS_DATA_CENTER -> OBJECTIVE_ASSESS_DATA_CENTER.text();
            case TELL_ROGELIO -> OBJECTIVE_TELL_ROGELIO.text();
            case TAKE_GUN -> OBJECTIVE_TAKE_GUN.text();
            case TAKE_PANEL -> OBJECTIVE_TAKE_PANEL.text();
            case CARRY_PANEL -> OBJECTIVE_CARRY_PANEL.text();
            case CATCH_THIEF -> OBJECTIVE_CATCH_THIEF.text();
            case REACH_VEGA -> OBJECTIVE_REACH_VEGA.text();
            case UNLOCK_LAB -> OBJECTIVE_UNLOCK_LAB.text();
            case LEAVE_LAB -> OBJECTIVE_LEAVE_LAB.text();
            case CONNECT_PANEL -> OBJECTIVE_CONNECT_PANEL.text();
            case CHECK_VEGA -> OBJECTIVE_CHECK_VEGA.text();
            case UNPLUG_COFFEE -> OBJECTIVE_UNPLUG_COFFEE.text();
            case WAKE_VEGA -> OBJECTIVE_WAKE_VEGA.text();
            case INSTALL_TRANSLATOR -> OBJECTIVE_INSTALL_TRANSLATOR.text();
            case MEET_ANIMALS -> OBJECTIVE_MEET_ANIMALS.text();
            case REPORT_VEGA -> OBJECTIVE_REPORT_VEGA.text();
            case COMPLETE -> "";
        };
    }
}
