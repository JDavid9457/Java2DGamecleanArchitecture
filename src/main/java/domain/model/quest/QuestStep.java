package domain.model.quest;

/**
 * What the player has to do now in the story, in order. The names are written
 * in saved games: they must not change.
 */
public enum QuestStep {
    /** They have just woken up in the refuge of Don Rogelio. */
    WAKE_UP,
    /** Water from the pond, for Don Rogelio. */
    FILL_CANTEEN,
    /** The canteen is full: he is waiting for it. */
    BRING_WATER,
    /** The copper of the plane, before the looters take it. */
    SALVAGE_WIRE,
    /** Wood, with the axe he gave them. */
    CHOP_WOOD,
    /** Stones, and gold from the mine: it conducts. */
    MINE_CONDUCTORS,
    /** A hunter robot has to change sides, with the phone. */
    HACK_ROBOT,
    /** The data center that was switched off: what does it need? */
    ASSESS_DATA_CENTER,
    /** Back to Don Rogelio with the list. */
    TELL_ROGELIO,
    /** The soldiers took the panels of the plane; first, a gun from one of them. */
    TAKE_GUN,
    /** A solar panel from their camp in the desert, and back with it. */
    TAKE_PANEL,
    /** The panel, to the data center: a thief comes out on the way. */
    CARRY_PANEL,
    /** He has it: he has to be caught. */
    CATCH_THIEF,
    /** With the panel, to the data center: the ground gives way at its door. */
    REACH_VEGA,
    /** In the hidden laboratory: its way out is locked. */
    UNLOCK_LAB,
    /** The way out is open: they have to get to it. */
    LEAVE_LAB,
    /** The panel, in the rack beside the data center. */
    CONNECT_PANEL,
    /** There is power: how is the intelligence? */
    CHECK_VEGA,
    /** The coffee machine eats nearly all of it. */
    UNPLUG_COFFEE,
    /** Now there is enough for the intelligence. */
    WAKE_VEGA,
    /** She hears the animals: she has something for the player's phone. */
    INSTALL_TRANSLATOR,
    /** Nine animals with a collar, and what each of them wants. */
    MEET_ANIMALS,
    /** Back to her with what they said. */
    REPORT_VEGA,
    /** This part of the story is over. */
    COMPLETE;

    /** @return the step after this one; the last one stays */
    public QuestStep next() {
        return this == COMPLETE ? this : values()[ordinal() + 1];
    }
}
