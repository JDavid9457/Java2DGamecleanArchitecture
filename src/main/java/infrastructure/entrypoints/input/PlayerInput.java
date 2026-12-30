package infrastructure.entrypoints.input;

import java.util.Objects;

import domain.model.game.GameAction;
import domain.model.game.PointerEvent;
import domain.model.game.gateway.InputPort;
import infrastructure.entrypoints.keyboard.KeyHandler;
import infrastructure.entrypoints.mouse.MouseHandler;

/** Everything the player does, keyboard and mouse together, behind the game's InputPort. */
public class PlayerInput implements InputPort {

    private final KeyHandler keyboard;
    private final MouseHandler mouse;

    /**
     * @throws NullPointerException if an argument is null
     */
    public PlayerInput(KeyHandler keyboard, MouseHandler mouse) {
        this.keyboard = Objects.requireNonNull(keyboard, "keyboard");
        this.mouse = Objects.requireNonNull(mouse, "mouse");
    }

    @Override
    public boolean isHeld(GameAction action) {
        return keyboard.isHeld(action);
    }

    @Override
    public GameAction pollPressed() {
        return keyboard.pollPressed();
    }

    @Override
    public PointerEvent pollPointer() {
        return mouse.poll();
    }
}
