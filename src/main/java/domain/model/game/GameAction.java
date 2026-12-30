package domain.model.game;

/**
 * What the player wants to do, independent of which key was pressed.
 * KeyHandler translates keyboard keys into these actions, so the game
 * logic never needs to know about KeyEvent codes.
 */
public enum GameAction {
    UP,          // W
    DOWN,        // S
    LEFT,        // A
    RIGHT,       // D
    CONFIRM,     // Enter
    SHOOT,       // F
    GUARD,       // Space (held: the shield is up)
    THROW,       // G (throw a small stone)
    THROW_BOTTLE, // B (throw an empty bottle)
    THROW_GRENADE, // E (throw a grenade)
    THROW_MOLOTOV, // Q (throw a molotov cocktail)
    HACK,        // H (take out the phone near a robot)
    CHANGE_ROUNDS, // X (choose other bullets for the gun)
    PAUSE,       // P
    CHARACTER,   // C
    MAP,         // M (open or close the explored map)
    MENU,        // Escape
    RELOAD_MAP,  // R (debug: reload the current map file)
    ADVANCE_TIME, // T (debug: the clock jumps one hour ahead)
    TOGGLE_RAIN  // Y (test: the rain starts or stops)
}
