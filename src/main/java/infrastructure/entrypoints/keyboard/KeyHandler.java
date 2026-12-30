package infrastructure.entrypoints.keyboard;

import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

import domain.model.game.GameAction;

/**
 * Only records keyboard input; it does not change the game.
 *
 * Swing calls keyPressed/keyReleased on its own thread (the EDT), while the
 * game runs on the game thread. So this class just stores what happened in
 * thread-safe collections, and the game thread reads them once per frame
 * (see domain.usecase.input.InputDispatcherUseCase). That way all game state is only
 * ever changed from one thread.
 */
public class KeyHandler implements KeyListener, FocusListener {

    private static final Map<Integer, GameAction> KEY_BINDINGS = Map.ofEntries(
            Map.entry(KeyEvent.VK_W, GameAction.UP),
            Map.entry(KeyEvent.VK_S, GameAction.DOWN),
            Map.entry(KeyEvent.VK_A, GameAction.LEFT),
            Map.entry(KeyEvent.VK_D, GameAction.RIGHT),
            Map.entry(KeyEvent.VK_ENTER, GameAction.CONFIRM),
            Map.entry(KeyEvent.VK_F, GameAction.SHOOT),
            Map.entry(KeyEvent.VK_SPACE, GameAction.GUARD),
            Map.entry(KeyEvent.VK_G, GameAction.THROW),
            Map.entry(KeyEvent.VK_B, GameAction.THROW_BOTTLE),
            Map.entry(KeyEvent.VK_E, GameAction.THROW_GRENADE),
            Map.entry(KeyEvent.VK_Q, GameAction.THROW_MOLOTOV),
            Map.entry(KeyEvent.VK_H, GameAction.HACK),
            Map.entry(KeyEvent.VK_X, GameAction.CHANGE_ROUNDS),
            Map.entry(KeyEvent.VK_P, GameAction.PAUSE),
            Map.entry(KeyEvent.VK_C, GameAction.CHARACTER),
            Map.entry(KeyEvent.VK_M, GameAction.MAP),
            Map.entry(KeyEvent.VK_ESCAPE, GameAction.MENU),
            Map.entry(KeyEvent.VK_R, GameAction.RELOAD_MAP),
            Map.entry(KeyEvent.VK_T, GameAction.ADVANCE_TIME),
            Map.entry(KeyEvent.VK_Y, GameAction.TOGGLE_RAIN));

    // Keys currently held down (used for walking and shooting)
    private final Set<GameAction> held = ConcurrentHashMap.newKeySet();

    // Key presses not yet handled by the game thread (used for menus and commands)
    private final Queue<GameAction> pressed = new ConcurrentLinkedQueue<>();

    @Override
    public void focusGained(FocusEvent e) {
        // Nothing to do: the keys arrive again
    }

    // In another window the keys are released without telling the game: forget them, or the player walks on alone
    @Override
    public void focusLost(FocusEvent e) {
        held.clear();
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }

    @Override
    public void keyPressed(KeyEvent e) {
        GameAction action = KEY_BINDINGS.get(e.getKeyCode());
        if (action != null) {
            held.add(action);
            pressed.add(action);
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        GameAction action = KEY_BINDINGS.get(e.getKeyCode());
        if (action != null) {
            held.remove(action);
        }
    }

    /** @return true while the key for this action is held down */
    public boolean isHeld(GameAction action) {
        return held.contains(action);
    }

    /** The oldest key press not yet handled, or null if there is none. */
    public GameAction pollPressed() {
        return pressed.poll();
    }
}
