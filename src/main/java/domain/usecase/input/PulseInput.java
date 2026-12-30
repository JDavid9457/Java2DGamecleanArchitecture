package domain.usecase.input;

import java.util.Objects;
import java.util.Optional;

import domain.model.game.GameAction;
import domain.model.game.PointerEvent;
import domain.model.game.SoundId;
import domain.model.hack.HackPhase;
import domain.model.hack.PulsePuzzle;
import domain.model.hack.PulseWave;
import domain.model.hack.PulseWave.Dial;
import domain.model.menu.MenuArea;
import domain.usecase.hack.Hacking;

/**
 * Tuning the electronic pulse. Keys: UP / DOWN choose the dial, LEFT / RIGHT
 * move it and ENTER locks the signal. Mouse: the dials are clicked or dragged,
 * and the button locks the signal.
 */
public class PulseInput extends StateInput {

    /** The rows after the dials, which have the number of their {@link Dial}. */
    public static final int LOCK_ROW = Dial.values().length;
    // Per key press: a held key is sent again and again
    private static final int STEP = 2;

    private final Hacking hacking;

    PulseInput(MenuDesk desk, Hacking hacking) {
        super(desk);
        this.hacking = Objects.requireNonNull(hacking, "hacking");
    }

    /** The dials are shown: the first one is chosen, and the mouse holds none. */
    void open() {
        ui.selectedOption = 0;
        ui.grabbedSlider = null;
    }

    @Override
    public void handle(GameAction action) {
        switch (action) {
            case CONFIRM -> lock();
            case LEFT -> turn(-STEP);
            case RIGHT -> turn(STEP);
            default -> moveMenuCursor(action, LOCK_ROW, true);
        }
    }

    private void turn(int steps) {
        if (ui.selectedOption < LOCK_ROW) {
            Dial dial = Dial.values()[ui.selectedOption];
            hacking.pulse().ifPresent(pulse -> tune(pulse, dial, pulse.yours().at(dial) + steps));
        }
    }

    // The moment both signals are alike is heard too
    private void tune(PulsePuzzle pulse, Dial dial, int value) {
        boolean before = pulse.isAlike();
        pulse.tune(dial, value);
        if (pulse.isAlike() && !before) {
            audio.playSoundEffect(SoundId.BEEP);
        }
    }

    private void lock() {
        hacking.lockPulse();
        if (hacking.phase() != HackPhase.PULSING) {
            open();
        }
    }

    @Override
    public void handlePointer(PointerEvent event) {
        switch (event.type()) {
            case RELEASE -> ui.grabbedSlider = null;
            case DRAG -> dragDial(event.x());
            default -> point(event);
        }
    }

    private void point(PointerEvent event) {
        Optional<MenuArea> dial = clickedArea(event, MenuArea.Kind.SLIDER);
        if (event.isClick()) {
            ui.grabbedSlider = dial.orElse(null);
        }
        if (dial.isPresent()) {
            dragDial(event.x());
        } else if (pointAtOption(event, true)) {
            lock();
        }
    }

    private void dragDial(int x) {
        if (ui.grabbedSlider != null) {
            ui.selectedOption = ui.grabbedSlider.option();
            Dial dial = Dial.values()[ui.selectedOption];
            hacking.pulse().ifPresent(pulse ->
                    tune(pulse, dial, ui.grabbedSlider.levelAt(x, PulseWave.MAX)));
        }
    }
}
