package domain.model.vehicle;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import domain.model.geometry.Direction;

/** How far the truck's repair has got, and where it was left. */
public final class TruckState {

    /**
     * Where the truck stands.
     *
     * @param x      world pixels
     * @param y      world pixels
     * @param facing where it points, not null
     */
    public record Parking(int x, int y, Direction facing) {

        public Parking {
            Objects.requireNonNull(facing, "facing");
        }
    }

    private final Map<CarPart, Integer> fitted = new EnumMap<>(CarPart.class);
    private Parking parking;

    /** @return how many of those it already has, &gt;= 0 */
    public int fitted(CarPart part) {
        return fitted.getOrDefault(Objects.requireNonNull(part, "part"), 0);
    }

    /** @return how many of those it still needs, &gt;= 0 */
    public int missing(CarPart part) {
        return part.needed() - fitted(part);
    }

    /**
     * Puts one part in its place.
     *
     * @param part not null
     * @return false if it needed no more of those: nothing changes
     */
    public boolean fit(CarPart part) {
        if (missing(part) == 0) {
            return false;
        }
        fitted.merge(part, 1, Integer::sum);
        return true;
    }

    /** @return true once it has every part: it can be driven */
    public boolean isFixed() {
        return Stream.of(CarPart.values()).allMatch(part -> missing(part) == 0);
    }

    /** @return where it was left, or empty if nobody has moved it yet */
    public Optional<Parking> parking() {
        return Optional.ofNullable(parking);
    }

    /** @param place where it stands now, not null */
    public void park(Parking place) {
        parking = Objects.requireNonNull(place, "place");
    }

    /** As it is when a new game starts: broken, and where it was abandoned. */
    public void clear() {
        fitted.clear();
        parking = null;
    }
}
