package domain.usecase.item;

import java.util.Objects;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.item.Rounds;
import domain.model.text.GameText;

/** A box of shells or of special bullets: they go straight to the pouch. */
public class RoundsBoxUseCase extends PickupUseCase {

    private final Rounds rounds;

    /**
     * @param events the game it belongs to, not null
     * @param rounds what it holds, not null
     */
    public RoundsBoxUseCase(GameEvents events, Rounds rounds) {
        super(events);
        this.rounds = Objects.requireNonNull(rounds, "rounds");
        name = rounds.displayName();
        image = Sprite.tile(rounds.lot().image());
        description = GameText.itemDescription(name, rounds.description());
        price = rounds.lot().price();
    }

    @Override
    protected void applyTo(ItemUser user) {
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.ROUNDS_GAINED.formatted(rounds.lot().units(), name));
        user.pouch().add(rounds.ammo(), rounds.lot().units());
    }

    @Override
    public ItemId id() {
        return rounds.id();
    }
}
