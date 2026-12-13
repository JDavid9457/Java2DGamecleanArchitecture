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
        switch (entity.direction) {
            case UP:
                return first ? entity.up1 : entity.up2;
            case DOWN:
                return first ? entity.down1 : entity.down2;
            case LEFT:
                return first ? entity.left1 : entity.left2;
            default:
                return first ? entity.right1 : entity.right2;
        }
    }

    /** First walking frame for the entity's direction: how it looks standing still. */
    public static Sprite standingFrame(Entity entity) {
        switch (entity.direction) {
            case UP:
                return entity.up1;
            case DOWN:
                return entity.down1;
            case LEFT:
                return entity.left1;
            default:
                return entity.right1;
        }
    }

    /** Attacking frame for the entity's direction and animation step (1 or 2). */
    public static Sprite attackFrame(Entity entity) {
        boolean first = entity.spriteFrame == Entity.FIRST_FRAME;
        switch (entity.direction) {
            case UP:
                return first ? entity.attackUp1 : entity.attackUp2;
            case DOWN:
                return first ? entity.attackDown1 : entity.attackDown2;
            case LEFT:
                return first ? entity.attackLeft1 : entity.attackLeft2;
            default:
                return first ? entity.attackRight1 : entity.attackRight2;
        }
    }

    /** @param opacity 0 = invisible, 1 = solid */
    public static void setOpacity(Graphics2D g2, float opacity) {
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, opacity));
    }
}
