package domain.usecase.input;

import java.util.Map;
import java.util.Objects;

import domain.model.game.GameAction;
import domain.model.game.GameState;
import domain.model.game.PointerEvent;
import domain.model.geometry.Direction;
import domain.model.hack.HackOrder;
import domain.model.hack.HackPhase;
import domain.usecase.hack.Hacking;

/** The phone is out: hack or not, line up the signal, choose an order and, to send the robot away, the place. */
public class HackInput extends StateInput {

    /** Options of the first menu: hack, and put the phone away. */
    public static final int HACK_OPTION = 0;
    private static final int MENU_LAST = 1;
    private static final HackOrder[] ORDERS = HackOrder.values();
    private static final Map<GameAction, Direction> ARROWS = Map.of(
            GameAction.UP, Direction.UP, GameAction.DOWN, Direction.DOWN,
            GameAction.LEFT, Direction.LEFT, GameAction.RIGHT, Direction.RIGHT);

    private final Hacking hacking;

    public HackInput(MenuDesk desk, Hacking hacking) {
        super(desk);
        this.hacking = Objects.requireNonNull(hacking, "hacking");
    }

    @Override
    public void handle(GameAction action) {
        switch (action) {
            case MENU, HACK -> hacking.cancel();
            case CONFIRM -> {
                if (hacking.enterPressed()) {
                    confirm();
                }
            }
            default -> move(action);
        }
        backToPlayIfPutAway();
    }

    private void move(GameAction action) {
        switch (hacking.phase()) {
            case MENU -> moveMenuCursor(action, MENU_LAST, true);
            case GUESSING -> hacking.terminal()
                    .ifPresent(terminal -> moveOverTerminal(action, terminal.entries().size()));
            case CHOOSING -> moveMenuCursor(action, ORDERS.length - 1, true);
            case PLACING -> {
                if (ARROWS.containsKey(action)) {
                    hacking.moveMark(ARROWS.get(action));
                }
            }
            default -> {
                // Lining up the signal only needs Enter
            }
        }
    }

    private void confirm() {
        switch (hacking.phase()) {
            case MENU -> chooseInMenu();
            case ALIGNING -> stopPiece();
            case GUESSING -> tryWord();
            case CHOOSING -> giveOrder();
            case PLACING -> hacking.send();
            default -> {
                // The phone is not out
            }
        }
    }

    private void chooseInMenu() {
        if (ui.selectedOption == HACK_OPTION) {
            hacking.hack();
        } else {
            hacking.cancel();
        }
    }

    // Two columns: up and down go through all the words and hints, left and right change the column
    private void moveOverTerminal(GameAction action, int entries) {
        if (action == GameAction.LEFT || action == GameAction.RIGHT) {
            selectOption((ui.selectedOption + entries / 2) % entries, true);
        } else {
            moveMenuCursor(action, entries - 1, true);
        }
    }

    private void tryWord() {
        hacking.choose(ui.selectedOption);
        if (hacking.phase() != HackPhase.GUESSING) {
            ui.selectedOption = 0;
        }
    }

    private void stopPiece() {
        hacking.stopPiece();
        ui.selectedOption = 0;
    }

    // Back to playing first: the order may open another screen (a level up)
    private void giveOrder() {
        HackOrder order = ORDERS[ui.selectedOption];
        if (order != HackOrder.GO_TO) {
            ui.changeState(GameState.PLAY);
        }
        hacking.give(order);
    }

    private void backToPlayIfPutAway() {
        if (!hacking.isActive() && ui.state() == GameState.HACKING) {
            ui.changeState(GameState.PLAY);
        }
    }

    @Override
    public void handlePointer(PointerEvent event) {
        HackPhase phase = hacking.phase();
        if (phase == HackPhase.PLACING) {
            hacking.pointMark(event.x(), event.y());
        }
        boolean overOption = phase == HackPhase.MENU || phase == HackPhase.GUESSING
                || phase == HackPhase.CHOOSING;
        boolean clicked = overOption ? pointAtOption(event, true) : event.isClick();
        if (clicked) {
            confirm();
            backToPlayIfPutAway();
        }
    }
}
