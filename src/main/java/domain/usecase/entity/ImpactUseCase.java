package domain.usecase.entity;

import java.util.Objects;

import domain.model.character.Edge;
import domain.model.geometry.Direction;

/**
 * How something hits a monster: which way it goes and along which line.
 *
 * @param way    where it is going, not null
 * @param x      left edge of the tile the shot (or whoever swings the weapon) is on, in pixels of the map
 * @param y      top edge of that tile
 * @param edge   how well it tears off each part of a body, not null
 */
public record ImpactUseCase(Direction way, int x, int y, Edge edge) {

    /** @throws NullPointerException if way or edge is null */
    public ImpactUseCase {
        Objects.requireNonNull(way, "way");
        Objects.requireNonNull(edge, "edge");
    }

    /**
     * @param from the shot, or who swings the weapon, not null
     * @param edge how well it tears off each part of a body, not null
     * @return a hit that goes where it faces, along its line
     */
    public static ImpactUseCase of(EntityUseCase from, Edge edge) {
        return new ImpactUseCase(from.direction(), from.worldX(), from.worldY(), edge);
    }
}
