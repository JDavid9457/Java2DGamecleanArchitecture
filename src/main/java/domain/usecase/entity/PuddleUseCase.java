package domain.usecase.entity;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.Sprite;

/** What is left on the floor in front of someone who has thrown up; it dries after a while. */
class PuddleUseCase extends EntityUseCase {

    private static final int LIFETIME_FRAMES = 15 * 60;
    private static final String IMAGE = "effect/vomit";

    private int framesLeft = LIFETIME_FRAMES;

    PuddleUseCase(Surroundings game, EntityUseCase from) {
        super(game);
        Sprite picture = Sprite.tile(IMAGE);
        look().useFramesForAllDirections(picture, picture);
        int step = game.dimensions().tileSize() / 2;
        moveTo(from.worldX() + from.direction().dx() * step, from.worldY() + step / 2 + from.direction().dy() * step);
    }

    @Override
    public void update() {
        framesLeft--;
        if (framesLeft <= 0) {
            vanish();
        }
    }

    // On the floor: everyone is drawn over it
    @Override
    public int depth() {
        return worldY - 2 * game.dimensions().tileSize();
    }
}
