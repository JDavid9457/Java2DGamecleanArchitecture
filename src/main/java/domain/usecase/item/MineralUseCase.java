package domain.usecase.item;

import java.util.Locale;
import java.util.Objects;

import domain.model.game.ItemId;
import domain.model.game.Ore;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** Gold, silver or a ruby, out of the mine: it is good for selling. */
public class MineralUseCase extends ItemUseCase {

    private final Ore ore;

    /**
     * @param events the game it belongs to, not null
     * @param ore    which one, not null
     */
    public MineralUseCase(GameEvents events, Ore ore) {
        super(events);
        this.ore = Objects.requireNonNull(ore, "ore");
        name = GameText.oreName(ore);
        description = GameText.itemDescription(name, GameText.ORE_DESCRIPTION);
        image = Sprite.tile("objects/" + ore.item().name().toLowerCase(Locale.ROOT));
        price = ore.price();
    }

    @Override
    public ItemId id() {
        return ore.item();
    }
}
