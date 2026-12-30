package domain.usecase.save;

import java.util.Objects;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import domain.model.geometry.Direction;
import domain.model.save.SaveSection;
import domain.model.save.gateway.Saveable;
import domain.model.vehicle.CarPart;
import domain.model.vehicle.TruckState;

/** Keeps which parts the truck has and where it was left. In older saves it is as in a new game. */
public class TruckSaveUseCase implements Saveable {

    private static final String KEY = "truck";
    private static final String X = "x";
    private static final String Y = "y";
    private static final String FACING = "facing";

    private final TruckState truck;

    /** @param truck not null */
    public TruckSaveUseCase(TruckState truck) {
        this.truck = Objects.requireNonNull(truck, "truck");
    }

    @Override
    public String key() {
        return KEY;
    }

    @Override
    public void writeTo(SaveSection out) {
        for (CarPart part : CarPart.values()) {
            out.putInt(part.name(), truck.fitted(part));
        }
        truck.parking().ifPresent(place -> out.putInt(X, place.x()).putInt(Y, place.y())
                .putString(FACING, place.facing().name()));
    }

    @Override
    public void readFrom(SaveSection in) {
        truck.clear();
        for (CarPart part : CarPart.values()) {
            IntStream.range(0, in.getInt(part.name(), 0)).forEach(i -> truck.fit(part));
        }
        String facing = in.getString(FACING, "");
        Stream.of(Direction.values()).filter(way -> way.name().equals(facing)).findFirst()
                .ifPresent(way -> truck.park(new TruckState.Parking(in.getInt(X, 0), in.getInt(Y, 0), way)));
    }
}
