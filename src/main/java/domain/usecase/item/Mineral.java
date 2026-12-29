package domain.usecase.item;

import java.util.Locale;
import java.util.Objects;

import domain.model.game.ItemId;
import domain.model.game.Ore;
import domain.model.game.Sprite;
import domain.model.gateways.GameEvents;
import domain.usecase.text.GameText;

/** Gold, silver or a ruby, out of the mine: it is good for selling. */
public class Mineral extends Item {

    private final Ore ore;

    /**
     * @param events the game it belongs to, not null
     * @param ore    which one, not null
     */
    public Mineral(GameEvents events, Ore ore) {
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
