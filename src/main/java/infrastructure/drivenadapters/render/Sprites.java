package infrastructure.drivenadapters.render;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;

import domain.model.game.Sprite;
import domain.usecase.entity.Entity;

/** Picks the sprite of the right animation frame of an entity and handles transparency. */
public final class Sprites {

    private Sprites() {
    }

    /** Walking frame for the entity's direction and animation step (1 or 2). */
    public static Sprite walkFrame(Entity entity) {
        boolean first = entity.spriteFrame == Entity.FIRST_FRAME;
        return switch (entity.direction) {
            case UP -> first ? entity.up1 : entity.up2;
            case DOWN -> first ? entity.down1 : entity.down2;
            case LEFT -> first ? entity.left1 : entity.left2;
            default -> first ? entity.right1 : entity.right2;
        };
    }

    /** First walking frame for the entity's direction: how it looks standing still. */
    public static Sprite standingFrame(Entity entity) {
        return switch (entity.direction) {
            case UP -> entity.up1;
            case DOWN -> entity.down1;
            case LEFT -> entity.left1;
            default -> entity.right1;
        };
    }

    /** Attacking frame for the entity's direction and animation step (1 or 2). */
    public static Sprite attackFrame(Entity entity) {
        boolean first = entity.spriteFrame == Entity.FIRST_FRAME;
        return switch (entity.direction) {
            case UP -> first ? entity.attackUp1 : entity.attackUp2;
            case DOWN -> first ? entity.attackDown1 : entity.attackDown2;
            case LEFT -> first ? entity.attackLeft1 : entity.attackLeft2;
            default -> first ? entity.attackRight1 : entity.attackRight2;
        };
    }

    /** @param opacity 0 = invisible, 1 = solid */
    public static void setOpacity(Graphics2D g2, float opacity) {
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, opacity));
    }
}
