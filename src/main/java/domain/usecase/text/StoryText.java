package domain.usecase.text;

import java.util.List;

import domain.model.quest.QuestStep;

/**
 * The words of the story: the opening scene, Don Rogelio and what has to be
 * done. Each page of a dialogue has at most four lines of some 40 letters;
 * {@link #PAGE} goes on to the next page.
 */
public final class StoryText {

    /** Between two pages of a dialogue. */
    public static final String PAGE = "\f";

    // ------------------------------------------------------------------
    // Opening scene
    // ------------------------------------------------------------------
    public static final String SCENE_CABIN = "One more deployment in one more city.\nFly in, fix the servers, fly home.";
    public static final String SCENE_WINDOW = "Wait... are those missiles?";
    public static final String SCENE_IMPACT = "BRACE! BRACE!";
    public static final String SCENE_WITNESS = "Rogelio: Good heavens... they shot down another one.";
    public static final String SCENE_BICYCLE =
            "Rogelio: Maybe somebody is still alive.\nAnd if not... there may be something useful left.";
    public static final String SCENE_DAYS_LATER = "Some days later...";
    public static final String SCENE_KEYS = "Enter: next   Esc: skip";

    // ------------------------------------------------------------------
    // Don Rogelio
    // ------------------------------------------------------------------
    public static final String ROGELIO = "Don Rogelio";
    public static final List<String> ROGELIO_DIALOGUES = List.of(
            "Money still works. The world ended and \nmoney still works. Funny, isn't it?",
            "I fixed cooling pumps in the data center \nfor thirty years. Nobody said thank you.",
            "They fought over memory chips, then over \nelectricity, then over water. \nNow they fight because they are used to it.");

    public static final String WELCOME = String.join(PAGE,
            "Easy, easy! You are alive. I am Rogelio. \nI pulled you out of the plane and brought \nyou here. You have slept for days.",
            "Your watch, your money, your bag... gone. \nThe looters got there before me. Sorry.",
            "This is the Great War: everybody wants the \nwater, the power and the chips for their AI. \nYour plane flew over the wrong country.",
            "The rules now: no papers, no mercy. The \nsoldiers shoot first and forget to ask. \nAnd do not walk outside at night.",
            "You look strong enough for a favour. \nTake my canteen and fill it at the pond, \noutside, to the east. Press Enter there.");
    public static final String WATER_REMINDER = "The pond is outside, east of my door. \nLook at the water and press Enter.";
    public static final String CANTEEN_FULL = "The canteen is full. \nIt smells a bit of kerosene.";
    public static final String WATER_THANKS = String.join(PAGE,
            "Clean water! Well... wet water. \nHere, my old sword and a shield. \nYou will need them more than I do.",
            "Now, your plane dropped good copper wire \nall the way from the north road. \nBring me 3 coils before the looters do.");
    public static final String WIRE_REMINDER = "3 coils of copper wire. One is next to \nthe wreck and the others are to the north. \nFollow the mark on your map.";
    public static final String WIRE_THANKS = String.join(PAGE,
            "Beautiful copper! People have died for \nless. The axe is yours now.",
            "Winter is coming and the power is not. \nCut some trees and bring me 5 logs.");
    public static final String WOOD_REMINDER = "5 logs. Hold the axe in your hand \n(press C to choose it) and hit a tree.";
    public static final String WOOD_THANKS = String.join(PAGE,
            "That will keep us warm. Take my pickaxe, \na flashlight and something for the pain. \nThe dead run faster in the dark.",
            "I need things that conduct: gold. It shows \nin the rock by the old mine, to the south. \nAnd 10 stones, to mend the wall.",
            "Do not go into the mine yet. It is full of \npeople who died and did not notice.");
    public static final String MINE_REMINDER = "One gold nugget, by the old mine, and 10 \nstones. The rocks break with the pickaxe. \nFight with the sword, not with the tool!";
    public static final String MINE_THANKS = String.join(PAGE,
            "Gold in a phone. Who would have thought? \nTake it: it works again, and it has a \nclock. No signal, of course.",
            "There are two data centers. The soldiers \nhave one. It works badly, and only for \nthem. The other one is switched off.",
            "There were solar panels in your plane. \nWith them, an engineer could start it \nagain. And you are an engineer, right?",
            "But first, you need company. I put an app \nin the phone. Go up to a hunter robot from \nbehind, press H and make it your friend.",
            "And take these two potions. Hunters do \nnot ask before they shoot.");
    public static final String ROBOT_REMINDER = "A hunter robot walks in the meadow to \nthe northwest. Go up to it from behind \nand press H. Do not let it see you!";
    public static final String ROBOT_JOINED = "The robot is on your side!";
    public static final String DATA_CENTER_REMINDER = "The data center that was switched off is \nin the fenced town, southwest, by the \nlake. See what it needs to start again.";
    public static final String PANELS_PLAN = String.join(PAGE,
            "Four panels, water and a network? Is that \nall? In my time it was a coffee and a kick.",
            "The soldiers took the panels from your \nplane. We will get them back, you and I. \nWell... mostly you. Rest now, engineer.");

    // ------------------------------------------------------------------
    // The data center
    // ------------------------------------------------------------------
    public static final String ASSESSMENT = String.join(PAGE,
            "V.E.G.A. - Status: DEACTIVATED. \nMaintenance mode. Engineer detected. \nRunning diagnostics...",
            "Power: 0%. Needs 4 solar panels. \nCooling: no water in the pipes. \nNetwork: no signal.",
            "Minimum to start: one panel (25%). \nThank you for holding. \nYour call is important to us.");

    // ------------------------------------------------------------------
    // Things
    // ------------------------------------------------------------------
    public static final String WRECK = "Plane wreck";
    public static final List<String> WRECK_DIALOGUES = List.of(
            "Your plane. Row 14 is not there any more.",
            "Somebody has taken the solar panels of \nthe cargo. There are tracks of boots.");
    public static final String COPPER_WIRE = "Copper wire";
    public static final String COPPER_WIRE_DESCRIPTION = "From the plane. It \nconducts electricity.";
    public static final String WOOD = "Wood";
    public static final String WOOD_DESCRIPTION = "A log. It burns, and \nit builds.";
    public static final String STONES = "Stones";
    public static final String GOLD = "Gold";
    public static final String BARE_HANDS = "Bare hands";
    public static final String BARE_HANDS_DESCRIPTION = "No weapon at all.";
    public static final String NOTHING_TO_FIGHT_WITH = "You have nothing to fight with!";
    public static final String NO_SHIELD = "No shield";
    public static final String NO_SHIELD_DESCRIPTION = "Nothing to hide behind.";

    // ------------------------------------------------------------------
    // What to do now
    // ------------------------------------------------------------------
    public static final String BACK_TO_ROGELIO = "Take it to Don Rogelio";

    private StoryText() {
    }

    /**
     * @param step not null
     * @return what to do in that step, in a few words; empty when it is all done
     */
    public static String objective(QuestStep step) {
        return switch (step) {
            case WAKE_UP -> "Talk to the old man";
            case FILL_CANTEEN -> "Fill the canteen at the pond";
            case BRING_WATER -> "Take the water to Don Rogelio";
            case SALVAGE_WIRE -> "Find the wire of the plane";
            case CHOP_WOOD -> "Cut trees with the axe";
            case MINE_CONDUCTORS -> "Break rocks and find gold by the mine";
            case HACK_ROBOT -> "Hack a hunter robot (H)";
            case ASSESS_DATA_CENTER -> "Check VEGA in the laboratory of the town";
            case TELL_ROGELIO -> "Tell Don Rogelio what it needs";
            case COMPLETE -> "";
        };
    }
}
