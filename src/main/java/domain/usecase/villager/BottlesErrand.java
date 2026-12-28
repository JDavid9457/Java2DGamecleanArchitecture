package domain.usecase.villager;

import domain.model.errand.ErrandId;
import domain.model.game.Ammo;
import domain.usecase.entity.Player;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;

/** Empty bottles for Bruno, who turns some of them into molotov cocktails for the player. */
public class BottlesErrand extends FetchErrand {

    static final int BOTTLES = 8;
    static final int MOLOTOVS = 5;

    /** @param game the place, not null */
    public BottlesErrand(Surroundings game) {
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
    protected boolean hasBroughtIt(Player player) {
        return player.pouch().count(Ammo.BOTTLE) >= BOTTLES;
    }

    @Override
    protected String reward(Player player) {
        player.pouch().use(Ammo.BOTTLE, BOTTLES);
        player.pouch().add(Ammo.MOLOTOV, MOLOTOVS);
        return GameText.BOTTLES_THANKS.formatted(MOLOTOVS);
    }
}
