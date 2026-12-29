package infrastructure.drivenadapters.ui.cutscene;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;

import domain.model.game.Sprite;

/** The shots on the ground: Don Rogelio, the crash and the bicycle. */
final class GroundShots {

    private static final Sprite SKY = new Sprite("cutscene/sky", 20, 12);
    private static final Sprite FAR_TREES = new Sprite("cutscene/forest_far", 40, 6);
    private static final Sprite FOREST = new Sprite("cutscene/forest", 40, 12);
    private static final Sprite ROGELIO_FROM_BEHIND = new Sprite("npc/rogelio_up_1", 4, 4);
    private static final Sprite BICYCLE = new Sprite("cutscene/bike", 4, 4);
    private static final Sprite PLANE_HIT = new Sprite("cutscene/plane_hit", 7, 3);
    private static final Sprite WRECK = new Sprite("vehicle/plane_wreck", 10, 6);
    private static final int DEBRIS = 26;
    private static final int PEDAL_FRAMES = 9;
    // The plane reaches the ground
    private static final double HIT = 0.24;
    private static final double GROUND_ROW = 9.2;

    private final Stage stage;

    GroundShots(Stage stage) {
        this.stage = stage;
    }

    private void forest(Graphics2D g2, double colsGone) {
        stage.put(g2, SKY, 0, 0);
        stage.scroll(g2, FAR_TREES, colsGone * 0.3, 2);
        stage.scroll(g2, FOREST, colsGone, 0);
    }

    void witness(Graphics2D g2, double t, int frame) {
        forest(g2, 4);
        double way = Stage.part(t, 0.05, 0.9);
        Spot plane = new Spot(Stage.between(-3, 21, way), Stage.between(0, 4.5, way));
        stage.smoke(g2, plane.plus(-0.5, -0.2), new Spot(-8, -1.6));
        stage.putTurned(g2, PLANE_HIT, plane, 0.22 + Math.sin(frame * 0.13) * 0.05);
        stage.put(g2, BICYCLE, 10.4, 6.3);
        stage.put(g2, ROGELIO_FROM_BEHIND, 7, 6);
    }

    void crash(Graphics2D g2, double t, int frame) {
        AffineTransform before = g2.getTransform();
        double after = Stage.part(t, HIT, 1);
        if (after > 0) {
            stage.shake(g2, frame, 0.35 * Math.pow(1 - after, 3));
        }
        forest(g2, 14);
        if (after == 0) {
            double way = t / HIT;
            Spot plane = new Spot(Stage.between(-3, 10, way), Stage.between(-1, GROUND_ROW - 1, way));
            stage.smoke(g2, plane.plus(-0.8, -0.8), new Spot(-8, -6));
            stage.putTurned(g2, PLANE_HIT, plane, 0.6);
        } else {
            wreckOnFire(g2, after, frame);
        }
        g2.setTransform(before);
        stage.veil(g2, Color.white, after == 0 ? 0 : 1 - Stage.part(after, 0, 0.12));
    }

    private void wreckOnFire(Graphics2D g2, double after, int frame) {
        stage.smoke(g2, new Spot(9, GROUND_ROW - 1), new Spot(-2.5, -9));
        stage.smoke(g2, new Spot(11.5, GROUND_ROW - 0.8), new Spot(-1.5, -8));
        stage.put(g2, WRECK, 5, GROUND_ROW - 4);
        stage.explosion(g2, new Spot(8.6, GROUND_ROW - 1.4), 1.8, frame % 30 / 30.0);
        stage.explosion(g2, new Spot(11.8, GROUND_ROW - 0.9), 1.3, (frame + 14) % 26 / 26.0);
        stage.explosion(g2, new Spot(10, GROUND_ROW - 1.5), 11, Stage.part(after, 0, 0.28));
        debris(g2, after * 2.6);
    }

    // Pieces of plane, earth and wood, thrown up from the crater; each one always takes the same way
    private void debris(Graphics2D g2, double time) {
        for (int i = 0; i < DEBRIS; i++) {
            double side = Math.sin(i * 12.9);
            double up = 7.5 + 3.5 * Math.sin(i * 78.2);
            double row = GROUND_ROW - 1 - up * time + 7 * time * time;
            if (row < GROUND_ROW + 1.4) {
                stage.putTurned(g2, Sprite.tile("cutscene/debris_" + (1 + i % 2)),
                        new Spot(10 + side * 8 * time, row), time * (4 + i % 5));
            }
        }
    }

    void bicycle(Graphics2D g2, double t, int frame) {
        forest(g2, frame * 0.07);
        // The smoke of the plane, far ahead
        stage.smoke(g2, new Spot(Stage.between(18.5, 16, t), 5), new Spot(-2.5, -5));
        int picture = 1 + frame / PEDAL_FRAMES % 2;
        double jump = Math.abs(Math.sin(frame * 0.16)) * 0.12;
        stage.put(g2, new Sprite("cutscene/rogelio_bike_" + picture, 5, 5), Stage.between(3, 9, t), 5.6 - jump);
    }
}
