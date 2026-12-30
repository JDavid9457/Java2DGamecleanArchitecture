package domain.usecase.time;

import java.util.Objects;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.character.Hunger;
import domain.model.game.SoundId;
import domain.model.text.GameText;
import domain.model.time.TimeOfDay;
import domain.usecase.entity.PlayerUseCase;

/**
 * Makes the player hungry at the hours of the meals, as the clock of the game
 * says, and tells them. Whoever starves walks slower and loses half a heart
 * every hour, but nobody dies of hunger.
 */
public class AppetiteUseCase {

    private final Surroundings game;
    private final GameClockUseCase clock;
    // The last minute counted; null right after a new game or a loaded one
    private TimeOfDay last;

    /**
     * @param game  where the player is, not null
     * @param clock the time of the day, not null
     */
    public AppetiteUseCase(Surroundings game, GameClockUseCase clock) {
        this.game = Objects.requireNonNull(game, "game");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** One frame: counts the minutes that have gone by. */
    public void update() {
        if (last == null) {
            last = clock.time();
        }
        while (!last.equals(clock.time())) {
            last = last.plusMinutes(1);
            tell(game.player().hunger().minute(last));
        }
    }

    /** The clock has been set to another time: what is in between does not count. */
    public void reset() {
        last = null;
    }

    private void tell(Hunger.Change change) {
        PlayerUseCase playerUseCase = game.player();
        switch (change) {
            case NONE -> { }
            case HUNGRY -> {
                game.events().playSound(SoundId.GROWL);
                game.events().showMessage(GameText.mealTime(last).text());
                playerUseCase.sayOneOf(GameText.HUNGRY_LINES.lines());
            }
            case STARVING -> {
                game.events().playSound(SoundId.GROWL);
                game.events().showMessage(GameText.STARVING.text());
            }
            case WEAKER -> {
                game.events().playSound(SoundId.GROWL);
                playerUseCase.life().drain(playerUseCase.life().current() > 1 ? 1 : 0);
                playerUseCase.sayOneOf(GameText.HUNGRY_LINES.lines());
            }
        }
    }
}
