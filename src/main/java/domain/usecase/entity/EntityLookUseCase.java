package domain.usecase.entity;

import java.util.Objects;

import domain.model.game.Sprite;
import domain.model.geometry.Direction;

/** The pictures of a character: walking, standing, attacking. Only names; infrastructure turns them into images. */
public class EntityLookUseCase {

    private SpriteSetUseCase walkSprites;
    private SpriteSetUseCase attackSprites;
    private boolean tall;
    private final GaitUseCase gaitUseCase = new GaitUseCase();

    /** The eight walking frames name_up_1, name_up_2 ... name_right_2, one tile each. */
    public void useWalkSprites(String name) {
        walkSprites = SpriteSetUseCase.walking(name);
    }

    /**
     * Someone taller than a tile, with a picture standing still, name_down_1,
     * and a whole cycle of steps after it.
     *
     * @param name  base name of the pictures, not null
     * @param steps how many pictures the cycle has, &gt;= 2
     */
    public void useFigureSprites(String name, int steps) {
        walkSprites = SpriteSetUseCase.striding(name, steps);
        tall = true;
    }

    /** Looks like these pictures from now on. */
    public void useWalkSprites(SpriteSetUseCase pictures) {
        walkSprites = Objects.requireNonNull(pictures, "pictures");
    }

    /** For characters that only have front images: name_down_1 / name_down_2 in every direction. */
    public void useFrontSprites(String name) {
        useFramesForAllDirections(Sprite.tile(name + "_down_1"), Sprite.tile(name + "_down_2"));
    }

    /** Uses the pictures of something several tiles wide and high, one pair for each direction. */
    public void useBigSprites(String name, int tiles) {
        walkSprites = SpriteSetUseCase.big(name, tiles);
    }

    /** Uses the same two walking frames whatever the direction. */
    public void useFramesForAllDirections(Sprite first, Sprite second) {
        walkSprites = SpriteSetUseCase.same(first, second);
    }

    /** The frames of attacking or aiming, longer than a tile. */
    public void useAttackSprites(String name, int tiles) {
        attackSprites = SpriteSetUseCase.swinging(name, tiles);
    }

    /** @return its pictures walking or standing */
    SpriteSetUseCase walkSprites() {
        return walkSprites;
    }

    /** @return its pictures attacking or aiming; null if it has none */
    SpriteSetUseCase attackSprites() {
        return attackSprites;
    }

    /** @return true if its pictures are those of a grown-up, a third bigger than a tile */
    boolean isTall() {
        return tall;
    }

    /**
     * One frame went by.
     *
     * @param pixels how far it has walked in it, 0 if it stands still
     */
    void advance(int pixels) {
        gaitUseCase.advance(pixels);
    }

    /**
     * @param direction  where it faces, not null
     * @param firstFrame which of the two pictures, for those without a whole cycle of steps
     * @return the picture of this moment
     */
    Sprite walkFrame(Direction direction, boolean firstFrame) {
        return walkSprites.isStride() ? gaitUseCase.picture(walkSprites, direction) : walkSprites.frame(direction,
                firstFrame);
    }
}
