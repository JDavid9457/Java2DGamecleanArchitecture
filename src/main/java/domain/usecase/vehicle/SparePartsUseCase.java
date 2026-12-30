package domain.usecase.vehicle;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.GameMap;
import domain.model.game.TileLocation;
import domain.model.vehicle.CarPart;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.TruckPartUseCase;

/** The parts of the truck lying about the world: each one in its place, until someone takes it. */
public final class SparePartsUseCase {

    private record Place(CarPart part, TileLocation where) {
    }

    private static final int WORLD = GameMap.WORLD.ordinal();
    // One in each corner of the world: the farmland, the quarry, the factory and the ruins
    private static final List<Place> PLACES = List.of(
            new Place(CarPart.WHEEL, new TileLocation(WORLD, 52, 111)),
            new Place(CarPart.WHEEL, new TileLocation(WORLD, 140, 80)),
            new Place(CarPart.ENGINE, new TileLocation(WORLD, 138, 113)),
            new Place(CarPart.FUEL, new TileLocation(WORLD, 19, 14)));

    private final Surroundings game;

    /** @param game the place, not null */
    public SparePartsUseCase(Surroundings game) {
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
    public Stream<TruckPartUseCase> onTheFloor() {
        return Stream.of(game.world().objectsHere()).filter(TruckPartUseCase.class::isInstance)
                .map(TruckPartUseCase.class::cast)
                .filter(part -> game.truck().missing(part.part()) > 0);
    }

    // On any map, in the player's bag or in the arms of a robot
    private long about(CarPart part) {
        Stream<ItemUseCase> floors = Stream.of(game.world().objects).flatMap(Stream::of);
        Stream<ItemUseCase> arms = Stream.of(game.world().monsters).flatMap(Stream::of).filter(Objects::nonNull)
                .map(EntityUseCase::carried).flatMap(Optional::stream);
        return Stream.concat(Stream.concat(floors, arms), game.player().inventory().items().stream())
                .filter(itemUseCase -> isPart(itemUseCase, part)).mapToLong(ItemUseCase::amount).sum();
    }

    static boolean isPart(ItemUseCase itemUseCase, CarPart part) {
        return itemUseCase instanceof TruckPartUseCase carried && carried.part() == part;
    }

    private void leave(Place place) {
        int tile = game.dimensions().tileSize();
        TruckPartUseCase part = new TruckPartUseCase(game.events(), place.part());
        part.moveTo(place.where().col() * tile, place.where().row() * tile);
        game.world().addObject(place.where().map(), part);
    }
}
