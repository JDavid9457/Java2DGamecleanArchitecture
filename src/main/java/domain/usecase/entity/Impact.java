package domain.usecase.entity;

import java.util.Objects;

import domain.model.geometry.Direction;

/**
 * How something hits a monster: which way it goes and along which line.
 *
 * @param way    where it is going, not null
 * @param x      left edge of the tile the shot (or whoever swings the weapon) is on, in pixels of the map
 * @param y      top edge of that tile
 * @param severs true if it can tear off a part of the body (bullets, axe, chainsaw)
 */
public record Impact(Direction way, int x, int y, boolean severs) {

    /** @throws NullPointerException if way is null */
    public Impact {
        Objects.requireNonNull(way, "way");
    }

    /**
     * @param from   the shot, or who swings the weapon, not null
     * @param severs true if it can tear off a part of the body
     * @return a hit that goes where it faces, along its line
     */
    public static Impact of(Entity from, boolean severs) {
        return new Impact(from.direction(), from.worldX(), from.worldY(), severs);
    }
}
