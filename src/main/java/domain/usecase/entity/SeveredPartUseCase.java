package domain.usecase.entity;

import java.util.Objects;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.Sprite;
import domain.model.geometry.Direction;

/** A part of a body, or what it held, that flies off, lies on the ground for a few seconds, blinks and disappears. */
public class SeveredPartUseCase extends EntityUseCase {

    /** How long it flies before it lies on the ground. */
    public static final int FLIGHT_FRAMES = 12;
    private static final int LYING_FRAMES = 6 * 60;
    private static final int SPEED = 3;

    private final int map;
    private int frames;

    /**
     * @param game    the place where it falls, not null
     * @param from    whose it was, not null
     * @param picture how it looks, not null
     * @param way     where it flies, not null
     */
    public SeveredPartUseCase(Surroundings game, EntityUseCase from, Sprite picture, Direction way) {
        super(game);
        Objects.requireNonNull(from, "from");
        moveTo(from.worldX(), from.worldY());
        look().useFramesForAllDirections(picture, picture);
        face(way);
        speed = SPEED;
        map = game.world().currentMap();
    }

    // On the ground: whoever stands there is drawn over it
    @Override
    public int depth() {
        return worldY - game.dimensions().tileSize();
    }

    @Override
    public void update() {
        if (map != game.world().currentMap()) {
            vanish(); // It stays behind on the other map
            return;
        }
        frames++;
        if (frames <= FLIGHT_FRAMES) {
            moveForward(direction);
        } else if (frames > LYING_FRAMES) {
            startDying();
            updateDying();
        }
    }
}
