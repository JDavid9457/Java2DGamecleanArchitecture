package domain.usecase.input;

import java.util.Map;
import java.util.Objects;

import domain.model.game.GameAction;
import domain.model.game.GameState;
import domain.model.game.PointerEvent;
import domain.model.geometry.Direction;
import domain.model.hack.CircuitPuzzle;
import domain.model.hack.ExploitPuzzle;
import domain.model.hack.HackOrder;
import domain.model.hack.HackPhase;
import domain.usecase.hack.HackingUseCase;

/** The phone is out: hack or not, line up the signal, choose an order and, to send the robot away, the place. */
public class HackInputUseCase extends StateInputUseCase {

    /** Options of the first menu: hack, and put the phone away. */
    public static final int HACK_OPTION = 0;
    private static final int MENU_LAST = 1;
    private static final HackOrder[] ORDERS = HackOrder.values();
    private static final Map<GameAction, Direction> ARROWS = Map.of(
            GameAction.UP, Direction.UP, GameAction.DOWN, Direction.DOWN,
            GameAction.LEFT, Direction.LEFT, GameAction.RIGHT, Direction.RIGHT);

    private final HackingUseCase hackingUseCase;
    private final PulseInputUseCase pulse;

    public HackInputUseCase(MenuDeskUseCase desk, HackingUseCase hackingUseCase) {
        super(desk);
        this.hackingUseCase = Objects.requireNonNull(hackingUseCase, "hacking");
        pulse = new PulseInputUseCase(desk, hackingUseCase);
    }

    @Override
    public void handle(GameAction action) {
        switch (action) {
            case MENU, HACK -> hackingUseCase.cancel();
            case CONFIRM -> {
                if (hackingUseCase.isNewPress(action)) {
                    confirm();
                }
            }
            default -> move(action);
        }
        backToPlayIfPutAway();
    }

    private void move(GameAction action) {
        switch (hackingUseCase.phase()) {
            case MENU -> {
                if (action == GameAction.LEFT || action == GameAction.RIGHT) {
                    hackingUseCase.cycleTechnique(action == GameAction.LEFT ? -1 : 1);
                } else {
                    moveMenuCursor(action, MENU_LAST, true);
                }
            }
            case GUESSING -> hackingUseCase.terminal()
                    .ifPresent(terminal -> moveOverTerminal(action, terminal.entries().size()));
            case SCRIPTING -> {
                if (ARROWS.containsKey(action) && hackingUseCase.isNewPress(action)) {
                    hackingUseCase.enterCommand(ARROWS.get(action));
                }
            }
            case PULSING -> pulse.handle(action);
            case WIRING -> moveOverGrid(action, CircuitPuzzle.SIZE);
            case EXPLOITING -> moveOverGrid(action, ExploitPuzzle.SIZE);
            case CHOOSING -> moveMenuCursor(action, ORDERS.length - 1, true);
            case PLACING -> {
                if (ARROWS.containsKey(action)) {
                    hackingUseCase.moveMark(ARROWS.get(action));
                }
            }
            default -> {
                // Lining up the signal only needs Enter
            }
        }
    }

    private void confirm() {
        switch (hackingUseCase.phase()) {
            case MENU -> chooseInMenu();
            case ALIGNING -> stopPiece();
            case PULSING -> pulse.handle(GameAction.CONFIRM);
            case GUESSING -> tryWord();
            case WIRING -> rotateSelectedCircuit();
            case EXPLOITING -> probeSelectedExploit();
            case CHOOSING -> giveOrder();
            case PLACING -> hackingUseCase.send();
            default -> {
                // The phone is not out
            }
        }
    }

    private void chooseInMenu() {
        if (ui.selectedOption == HACK_OPTION) {
            hackingUseCase.hack();
            pulse.open();
        } else {
            hackingUseCase.cancel();
        }
    }

    private void moveOverGrid(GameAction action, int size) {
        int col = ui.selectedOption % size;
        int row = ui.selectedOption / size;
        switch (action) {
            case UP -> row = (row + size - 1) % size;
            case DOWN -> row = (row + 1) % size;
            case LEFT -> col = (col + size - 1) % size;
            case RIGHT -> col = (col + 1) % size;
            default -> {
                return;
            }
        }
        selectOption(row * size + col, true);
    }

    private void rotateSelectedCircuit() {
        int size = CircuitPuzzle.SIZE;
        hackingUseCase.rotateCircuit(ui.selectedOption % size, ui.selectedOption / size);
        if (hackingUseCase.phase() != HackPhase.WIRING) {
            ui.selectedOption = 0;
        }
    }

    private void probeSelectedExploit() {
        int size = ExploitPuzzle.SIZE;
        hackingUseCase.probeExploit(ui.selectedOption % size, ui.selectedOption / size);
        if (hackingUseCase.phase() != HackPhase.EXPLOITING) {
            ui.selectedOption = 0;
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
        hackingUseCase.choose(ui.selectedOption);
        if (hackingUseCase.phase() != HackPhase.GUESSING) {
            ui.selectedOption = 0;
        }
    }

    private void stopPiece() {
        hackingUseCase.stopPiece();
        ui.selectedOption = 0;
    }

    // Back to playing first: the order may open another screen (a level up)
    private void giveOrder() {
        HackOrder order = ORDERS[ui.selectedOption];
        if (order != HackOrder.GO_TO) {
            ui.changeState(GameState.PLAY);
        }
        hackingUseCase.give(order);
    }

    private void backToPlayIfPutAway() {
        if (!hackingUseCase.isActive() && ui.state() == GameState.HACKING) {
            ui.changeState(GameState.PLAY);
        }
    }

    @Override
    public void handlePointer(PointerEvent event) {
        HackPhase phase = hackingUseCase.phase();
        if (phase == HackPhase.PLACING) {
            hackingUseCase.pointMark(event.x(), event.y());
        }
        if (phase == HackPhase.PULSING) {
            pulse.handlePointer(event);
            return;
        }
        boolean overOption = phase == HackPhase.MENU || phase == HackPhase.GUESSING
                || phase == HackPhase.WIRING || phase == HackPhase.EXPLOITING
                || phase == HackPhase.CHOOSING;
        boolean clicked = overOption ? pointAtOption(event, true) : event.isClick();
        if (clicked) {
            confirm();
            backToPlayIfPutAway();
        }
    }
}
