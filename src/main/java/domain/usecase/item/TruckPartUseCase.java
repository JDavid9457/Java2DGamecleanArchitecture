package domain.usecase.item;

import java.util.Objects;

import domain.model.game.ItemId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;
import domain.model.vehicle.CarPart;

/** A wheel, the engine or a can of fuel for the old truck. Nobody pays for them: they are only useful there. */
public class TruckPartUseCase extends ItemUseCase {

    // The engine makes whoever carries it slower
    private static final int ENGINE_LOAD = 2;

    private final CarPart part;

    /**
     * @param events the game it belongs to, not null
     * @param part   which one it is, not null
     */
    public TruckPartUseCase(GameEvents events, CarPart part) {
        super(events);
        this.part = Objects.requireNonNull(part, "part");
        name = GameText.partName(part);
        description = GameText.itemDescription(name, GameText.PART_DESCRIPTION);
        image = Sprite.tile(switch (part) {
            case WHEEL -> "objects/car_wheel";
            case ENGINE -> "objects/car_engine";
            case FUEL -> "objects/fuel_can";
        });
    }

    /** @return which part it is, never null */
    public CarPart part() {
        return part;
    }

    @Override
    public int load() {
        return part == CarPart.ENGINE ? ENGINE_LOAD : 0;
    }

    @Override
    public ItemId id() {
        return switch (part) {
            case WHEEL -> ItemId.CAR_WHEEL;
            case ENGINE -> ItemId.CAR_ENGINE;
            case FUEL -> ItemId.FUEL_CAN;
        };
    }
}
