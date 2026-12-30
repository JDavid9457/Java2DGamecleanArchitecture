package domain.usecase.entity;

import domain.model.character.BodyPart;
import domain.model.geometry.Direction;

/**
 * Which part of a body a hit reaches. A hit from the side (left or right)
 * reaches the head if it comes high, the legs if low and an arm in between;
 * one from above or below, the head if it is centered and an arm if not.
 */
public final class HitZoneUseCase {

    // How far off center a hit still counts as centered, in pixels (a tile is 48)
    private static final int CENTER = 8;
    private static final int HALF_TILE = 24;

    private HitZoneUseCase() {
    }

    /**
     * @param impactUseCase how it is hit, not null
     * @param target        who is hit, where it stands and facing where it does; not null
     * @return the part that is reached, never null (it may already be lost)
     */
    public static BodyPart reachedBy(ImpactUseCase impactUseCase, EntityUseCase target) {
        int offX = impactUseCase.x() - target.worldX();
        int offY = impactUseCase.y() - target.worldY();
        Direction way = impactUseCase.way();
        if (way.dx() != 0 && offY > CENTER) {
            return BodyPart.LEGS;
        }
        boolean head = way.dx() != 0 ? offY < -CENTER : Math.abs(offX) <= CENTER;
        if (head) {
            return BodyPart.HEAD;
        }
        // Half a tile back along its line: the arm on the side it comes from
        return nearestArm(target.direction(), offX - way.dx() * HALF_TILE, offY - way.dy() * HALF_TILE);
    }

    // The right hand of someone who faces (dx, dy) is towards (-dy, dx), because y grows downwards
    private static BodyPart nearestArm(Direction facing, int x, int y) {
        int towardsRight = facing.dx() * y - facing.dy() * x;
        return towardsRight >= 0 ? BodyPart.RIGHT_ARM : BodyPart.LEFT_ARM;
    }
}
