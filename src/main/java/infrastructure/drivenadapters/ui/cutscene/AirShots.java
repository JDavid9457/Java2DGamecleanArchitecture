package infrastructure.drivenadapters.ui.cutscene;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

import domain.model.game.Sprite;

/** The shots of the plane in the air: inside it, through its window and as it falls. */
final class AirShots {

    private static final Sprite SKY = new Sprite("cutscene/sky", 20, 12);
    private static final Sprite CLOUDS = new Sprite("cutscene/clouds", 40, 5);
    private static final Sprite CABIN = new Sprite("cutscene/cabin", 20, 12);
    private static final Sprite WINDOW = new Sprite("cutscene/window", 20, 12);
    private static final Sprite OTHER_PLANE = new Sprite("cutscene/plane_other", 7, 3);
    private static final Sprite PLANE_HIT = new Sprite("cutscene/plane_hit", 7, 3);
    private static final Sprite MISSILE = Sprite.tile("cutscene/missile");
    private static final Color ALARM = new Color(200, 20, 10);
    private static final double CLOUD_SPEED = 0.04;

    // When the missile reaches the other plane
    private static final double HIT = 0.55;

    private final Stage stage;

    AirShots(Stage stage) {
        this.stage = stage;
    }

    private void sky(Graphics2D g2, double cloudsGone, double cloudRow) {
        stage.put(g2, SKY, 0, 0);
        stage.scroll(g2, CLOUDS, cloudsGone, cloudRow);
    }

    void cabin(Graphics2D g2, double t, int frame) {
        sky(g2, frame * CLOUD_SPEED, 2.5);
        stage.put(g2, CABIN, 0, Math.sin(frame * 0.08) * 0.03);
    }

    void window(Graphics2D g2, double t, int frame) {
        sky(g2, frame * CLOUD_SPEED, 5);
        double fall = Stage.part(t, HIT, 1);
        double col = Stage.between(5, 10, Stage.part(t, 0, HIT)) + fall * 3;
        double row = 4 + fall * fall * 9;
        if (fall > 0) {
            stage.smoke(g2, new Spot(col - 1, row), new Spot(-4 * fall - 1, -4 * fall));
        }
        stage.putTurned(g2, OTHER_PLANE, new Spot(col, row), fall * 0.7);
        missile(g2, t, 0, 14);
        missile(g2, t, 0.12, 8.5);
        stage.explosion(g2, new Spot(10, 4), 5, Stage.part(t, HIT, HIT + 0.16));
        stage.put(g2, WINDOW, 0, Math.sin(frame * 0.08) * 0.03);
    }

    // They climb from the ground to where the plane will be; one of them misses it
    private void missile(Graphics2D g2, double t, double start, double fromCol) {
        double way = (t - start) / (HIT - start);
        boolean misses = start > 0;
        if (way < 0 || way > (misses ? 2 : 1)) {
            return;
        }
        double target = misses ? 6.8 : 10;
        double col = Stage.between(fromCol, target, way);
        double row = Stage.between(12, 4, way);
        stage.smoke(g2, new Spot(col, row + 0.5), new Spot((fromCol - target) * 0.4, 4));
        stage.putTurned(g2, MISSILE, new Spot(col, row), Math.atan2(target - fromCol, 8));
    }

    void impact(Graphics2D g2, double t, int frame) {
        AffineTransform before = g2.getTransform();
        stage.shake(g2, frame, 0.25 * (1 - t * 0.5));
        g2.rotate(0.12 * t);
        sky(g2, frame * 0.3, 2.5 - t * 4);
        stage.put(g2, CABIN, 0, 0);
        g2.setTransform(before);
        stage.veil(g2, ALARM, 0.25 + 0.2 * Math.sin(frame * 0.35));
        stage.veil(g2, Color.white, 1 - Stage.part(t, 0, 0.3));
    }

    void falling(Graphics2D g2, double t, int frame) {
        AffineTransform before = g2.getTransform();
        stage.shake(g2, frame, 0.04);
        sky(g2, frame * 0.12, 9 - t * 14);
        stage.scroll(g2, CLOUDS, frame * 0.2, 16 - t * 20);
        Spot plane = new Spot(Stage.between(4, 15, t), Stage.between(2.5, 8, t) + Math.sin(frame * 0.2) * 0.15);
        stage.smoke(g2, plane.plus(-0.6, -0.6), new Spot(-9, -5.5));
        stage.putTurned(g2, PLANE_HIT, plane, 0.45 + Math.sin(frame * 0.13) * 0.06);
        stage.explosion(g2, plane.plus(0.8, -0.4), 2 + Math.sin(frame * 0.6) * 0.4, frame % 24 / 24.0);
        g2.setTransform(before);
    }
}
