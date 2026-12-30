package domain.usecase.villager;

import java.util.Objects;
import java.util.Optional;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.errand.gateway.Errand;
import domain.model.errand.ErrandId;
import domain.model.errand.ErrandState;
import domain.model.game.SoundId;
import domain.usecase.entity.PlayerUseCase;

/** Bringing something to someone. It is remembered in the errands of the game, not in whoever asks for it. */
abstract class FetchErrandUseCase implements Errand {

    protected final Surroundings game;
    private final ErrandId id;

    /**
     * @param game the place, not null
     * @param id   which errand it is, not null
     */
    protected FetchErrandUseCase(Surroundings game, ErrandId id) {
        this.game = Objects.requireNonNull(game, "game");
        this.id = Objects.requireNonNull(id, "id");
    }

    // Whoever already has it when they are asked still hears what it is wanted for
    @Override
    public Optional<String> talk() {
        return switch (game.errands().state(id)) {
            case NOT_ASKED -> {
                game.errands().set(id, ErrandState.ASKED);
                yield Optional.of(ask());
            }
            case ASKED -> Optional.of(hasBroughtIt(game.player()) ? finish() : remind());
            case DONE -> Optional.empty();
        };
    }

    private String finish() {
        game.errands().set(id, ErrandState.DONE);
        game.events().playSound(SoundId.POWER_UP);
        return reward(game.player());
    }

    /** @return what they say the first time: what they want, and where it may be */
    protected abstract String ask();

    /** @return what they say while they wait */
    protected abstract String remind();

    /** @return true if the player carries what they want */
    protected abstract boolean hasBroughtIt(PlayerUseCase playerUseCase);

    /**
     * Takes it from the player and rewards them.
     *
     * @return what they say, thankful
     */
    protected abstract String reward(PlayerUseCase playerUseCase);
}
