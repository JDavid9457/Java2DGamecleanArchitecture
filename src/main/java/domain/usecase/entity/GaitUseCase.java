package domain.usecase.entity;

import domain.model.game.Sprite;
import domain.model.geometry.Direction;

/**
 * How someone walks: their legs move with the ground they cover, faster if
 * they run, and rest when they stop.
 */
class GaitUseCase {

    // Two steps, one with each leg, cover this many pixels
    private static final int CYCLE_PIXELS = 84;
    // Held up for a moment, they do not stand to attention
    private static final int REST_FRAMES = 6;

    private int covered;
    private int still = REST_FRAMES;

    /**
     * One frame went by.
     *
     * @param pixels how much ground they covered in it, 0 if none
     */
    void advance(int pixels) {
        if (pixels == 0) {
            still = Math.min(still + 1, REST_FRAMES);
            return;
        }
        still = 0;
        covered = (covered + pixels) % CYCLE_PIXELS;
    }

    /**
     * @param pictures of a whole cycle of steps, not null
     * @param way      where they face, not null
     * @return how they look now
     */
    Sprite picture(SpriteSetUseCase pictures, Direction way) {
        return still >= REST_FRAMES ? pictures.frame(way, true)
                : pictures.step(way, covered * pictures.steps() / CYCLE_PIXELS);
    }
}
