package domain.usecase.input;

import java.util.Objects;

import domain.model.game.GameAction;
import domain.model.game.GameState;
import domain.model.game.PointerEvent;
import domain.model.hack.HackOrder;
import domain.usecase.hack.Hacking;

/** The phone is out: first the arrows of the code, then the menu with what the robot can be told. */
public class HackInput extends StateInput {

    private static final HackOrder[] ORDERS = HackOrder.values();

    private final Hacking hacking;

    public HackInput(MenuDesk desk, Hacking hacking) {
        super(desk);
        this.hacking = Objects.requireNonNull(hacking, "hacking");
    }

    @Override
    public void handle(GameAction action) {
        if (action == GameAction.MENU) {
            hacking.cancel();
        } else if (!hacking.isChoosing()) {
            enterArrow(action);
        } else if (action == GameAction.CONFIRM) {
            giveOrder();
        } else {
            moveMenuCursor(action, ORDERS.length - 1, true);
        }
        if (!hacking.isActive() && ui.state() == GameState.HACKING) {
            ui.changeState(GameState.PLAY);
        }
    }

    private void enterArrow(GameAction action) {
        hacking.press(action);
        if (hacking.isChoosing()) {
            ui.selectedOption = 0;
        }
    }

    // Back to playing first: the order may open another screen (a level up)
    private void giveOrder() {
        ui.changeState(GameState.PLAY);
        hacking.give(ORDERS[ui.selectedOption]);
    }

    @Override
    public void handlePointer(PointerEvent event) {
        if (hacking.isChoosing() && pointAtOption(event, true)) {
            giveOrder();
        }
    }
}
