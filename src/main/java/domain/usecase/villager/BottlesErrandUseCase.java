package domain.usecase.villager;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.errand.ErrandId;
import domain.model.game.Ammo;
import domain.model.text.GameText;
import domain.usecase.entity.PlayerUseCase;

/** Empty bottles for Bruno, who turns some of them into molotov cocktails for the player. */
public class BottlesErrandUseCase extends FetchErrandUseCase {

    static final int BOTTLES = 8;
    static final int MOLOTOVS = 5;

    /** @param game the place, not null */
    public BottlesErrandUseCase(Surroundings game) {
        super(game, ErrandId.EMPTY_BOTTLES);
    }

    @Override
    protected String ask() {
        return GameText.BOTTLES_ASKED.formatted(BOTTLES);
    }

    @Override
    protected String remind() {
        return GameText.BOTTLES_REMINDER.formatted(BOTTLES, game.player().pouch().count(Ammo.BOTTLE));
    }

    @Override
    protected boolean hasBroughtIt(PlayerUseCase playerUseCase) {
        return playerUseCase.pouch().count(Ammo.BOTTLE) >= BOTTLES;
    }

    @Override
    protected String reward(PlayerUseCase playerUseCase) {
        playerUseCase.pouch().use(Ammo.BOTTLE, BOTTLES);
        playerUseCase.pouch().add(Ammo.MOLOTOV, MOLOTOVS);
        return GameText.BOTTLES_THANKS.formatted(MOLOTOVS);
    }
}
