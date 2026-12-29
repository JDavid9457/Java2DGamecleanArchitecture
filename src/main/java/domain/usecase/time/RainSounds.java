package domain.usecase.time;

import java.util.Objects;
import java.util.function.BooleanSupplier;

import domain.model.game.SoundId;
import domain.model.gateways.GameEvents;
import domain.usecase.text.GameText;

/**
 * Moves the weather every frame and lets the player know: a message when a
 * shower begins or ends, and the sound of the rain over and over while it
 * falls. All of it only outside: indoors the rain is not heard.
 */
public class RainSounds {

    /** The rain sound lasts about this long, so it is played again each time it ends. */
    static final int SOUND_FRAMES = 4 * 60;

    private final Weather weather;
    private final GameEvents events;
    private final BooleanSupplier outside;
    private int framesToNextSound;

    /**
     * @param weather what it moves and listens to, not null
     * @param events  where messages and sounds go, not null
     * @param outside tells whether the player is outside now, not null
     * @throws NullPointerException if an argument is null
     */
    public RainSounds(Weather weather, GameEvents events, BooleanSupplier outside) {
        this.weather = Objects.requireNonNull(weather, "weather");
        this.events = Objects.requireNonNull(events, "events");
        this.outside = Objects.requireNonNull(outside, "outside");
    }

    /** One frame of play: the weather moves, and the player hears it if outside. */
    public void update() {
        Weather.Change change = weather.tick();
        if (!outside.getAsBoolean()) {
            framesToNextSound = 0;
            return;
        }
        if (change == Weather.Change.STARTED) {
            events.showMessage(GameText.RAIN_STARTS.text());
        } else if (change == Weather.Change.STOPPED) {
            events.showMessage(GameText.RAIN_STOPS.text());
        }
        keepTheRainSounding();
    }

    private void keepTheRainSounding() {
        if (!weather.isRaining()) {
            framesToNextSound = 0;
            return;
        }
        if (framesToNextSound == 0) {
            events.playSound(SoundId.RAIN);
            framesToNextSound = SOUND_FRAMES;
        }
        framesToNextSound--;
    }
}
