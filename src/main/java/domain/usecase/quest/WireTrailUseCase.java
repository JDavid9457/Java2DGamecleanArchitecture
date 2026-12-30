package domain.usecase.quest;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.GameMap;
import domain.model.game.ItemId;
import domain.model.game.TileLocation;
import domain.model.quest.QuestStep;
import domain.usecase.item.CopperWireUseCase;
import domain.usecase.item.ItemUseCase;

/** The coils of copper wire the plane scattered as it fell: by the wreck and up to the north road. */
final class WireTrailUseCase {

    static final List<TileLocation> PLACES = List.of(at(63, 31), at(54, 23), at(57, 20));

    private final Surroundings game;

    WireTrailUseCase(Surroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    private static TileLocation at(int col, int row) {
        return new TileLocation(GameMap.WORLD.ordinal(), col, row);
    }

    /** Leaves the coils that are missing, neither carried nor lying about: there are always enough to go on. */
    void scatter() {
        int carried = SuppliesUseCase.of(QuestStep.SALVAGE_WIRE).getFirst().carried()
                .applyAsInt(game.player());
        int missing = SuppliesUseCase.WIRES - carried - (int) lying().count();
        PLACES.stream().filter(place -> lying().noneMatch(wire -> isAt(wire, place))).limit(Math.max(0, missing))
                .forEach(this::leaveAt);
    }

    /** @return where the coil nearest to the player lies, if there is any left */
    Optional<TileLocation> nearest() {
        int tile = game.dimensions().tileSize();
        return lying().min((one, other) -> Double.compare(distance(one), distance(other)))
                .map(wire -> at(wire.worldX() / tile, wire.worldY() / tile));
    }

    private Stream<ItemUseCase> lying() {
        return Stream.of(game.world().objects[GameMap.WORLD.ordinal()])
                .filter(item -> item != null && item.id() == ItemId.COPPER_WIRE);
    }

    private double distance(ItemUseCase wire) {
        return Math.hypot((double) wire.worldX() - game.player().worldX(),
                (double) wire.worldY() - game.player().worldY());
    }

    private boolean isAt(ItemUseCase wire, TileLocation place) {
        int tile = game.dimensions().tileSize();
        return wire.worldX() / tile == place.col() && wire.worldY() / tile == place.row();
    }

    private void leaveAt(TileLocation place) {
        int tile = game.dimensions().tileSize();
        ItemUseCase wire = new CopperWireUseCase(game.events());
        wire.moveTo(place.col() * tile, place.row() * tile);
        game.world().addObject(place.map(), wire);
    }
}
