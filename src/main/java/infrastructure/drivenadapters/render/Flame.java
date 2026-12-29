package infrastructure.drivenadapters.render;

import domain.model.game.Sprite;

/** The little flame of a hot tool: two pictures that take turns, so it flickers. */
public final class Flame {

    private static final Sprite FIRST = Sprite.tile("objects/flame_1");
    private static final Sprite SECOND = Sprite.tile("objects/flame_2");
    // Each picture stays this many frames
    private static final int FLICKER_FRAMES = 8;

    private Flame() {
    }

    /**
     * @param frame any counter that goes up by one each frame, &gt;= 0
     * @return the picture to draw on that frame
     */
    public static Sprite at(long frame) {
        return (frame / FLICKER_FRAMES) % 2 == 0 ? FIRST : SECOND;
    }
}
