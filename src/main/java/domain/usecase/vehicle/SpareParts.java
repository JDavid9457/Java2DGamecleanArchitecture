package domain.usecase.vehicle;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import domain.model.game.GameMap;
import domain.model.game.TileLocation;
import domain.model.vehicle.CarPart;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Item;
import domain.usecase.item.TruckPart;

/** The parts of the truck lying about the world: each one in its place, until someone takes it. */
public final class SpareParts {

    private record Place(CarPart part, TileLocation where) {
    }

    private static final int WORLD = GameMap.WORLD.ordinal();
    private static final List<Place> PLACES = List.of(
            new Place(CarPart.WHEEL, new TileLocation(WORLD, 34, 50)),
            new Place(CarPart.WHEEL, new TileLocation(WORLD, 80, 58)),
            new Place(CarPart.ENGINE, new TileLocation(WORLD, 19, 14)),
            new Place(CarPart.FUEL, new TileLocation(WORLD, 47, 74)));

    private final Surroundings game;

    /** @param game the place, not null */
    public SpareParts(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /** Puts in their places the parts the truck needs and nobody has: also those that were sold or lost. */
    public void scatter() {
        for (CarPart part : CarPart.values()) {
            long wanted = game.truck().missing(part) - about(part);
            PLACES.stream().filter(place -> place.part() == part).limit(Math.max(0, wanted)).forEach(this::leave);
        }
    }

    /** @return the parts on the floor of the map the player is on that the truck still needs */
    public Stream<TruckPart> onTheFloor() {
        return Stream.of(game.world().objectsHere()).filter(TruckPart.class::isInstance).map(TruckPart.class::cast)
                .filter(part -> game.truck().missing(part.part()) > 0);
    }

    // On any map, in the player's bag or in the arms of a robot
    private long about(CarPart part) {
        Stream<Item> floors = Stream.of(game.world().objects).flatMap(Stream::of);
        Stream<Item> arms = Stream.of(game.world().monsters).flatMap(Stream::of).filter(Objects::nonNull)
                .map(Entity::carried).flatMap(Optional::stream);
        return Stream.concat(Stream.concat(floors, arms), game.player().inventory().items().stream())
                .filter(item -> isPart(item, part)).mapToLong(Item::amount).sum();
    }

    static boolean isPart(Item item, CarPart part) {
        return item instanceof TruckPart carried && carried.part() == part;
    }

    private void leave(Place place) {
        int tile = game.dimensions().tileSize();
        TruckPart part = new TruckPart(game.events(), place.part());
        part.moveTo(place.where().col() * tile, place.where().row() * tile);
        game.world().addObject(place.where().map(), part);
    }
}
