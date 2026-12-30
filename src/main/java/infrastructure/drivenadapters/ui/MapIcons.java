package infrastructure.drivenadapters.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;

import domain.model.geometry.Direction;
import domain.model.time.DayPeriod;

/**
 * Small outlined pixel-style icons drawn inside the explored map panels,
 * matching the colours of the map markers and the clock HUD.
 */
final class MapIcons {

    private static final Color SUN = new Color(255, 205, 60);
    private static final Color DUSK_SUN = new Color(255, 140, 50);
    private static final Color MOON = new Color(225, 230, 255);
    private static final Color CLOUD = new Color(170, 188, 212);
    private static final Color RAIN = new Color(90, 195, 255);
    private static final Color WIND_CALM = new Color(130, 145, 165);
    private static final Color WIND_ACTIVE = new Color(185, 235, 255);
    private static final Color PIN = new Color(255, 100, 90);
    private static final Color TRUCK = new Color(235, 60, 50);
    private static final Color RUSTY_TRUCK = new Color(170, 105, 80);
    private static final float MOON_BITE = 0.35f;

    private MapIcons() {
    }

    /** In a square box: sun by day, orange low sun at dawn/dusk, crescent moon at night. */
    static void drawTime(Graphics2D g2, DayPeriod period, Rectangle box) {
        Area shape = new Area(new Ellipse2D.Float(box.x, box.y, box.width, box.width));
        Color color = period == DayPeriod.DAY ? SUN : DUSK_SUN;
        if (period == DayPeriod.NIGHT) {
            shape.subtract(new Area(new Ellipse2D.Float(box.x + box.width * MOON_BITE, box.y - box.width * MOON_BITE / 2,
                    box.width, box.width)));
            color = MOON;
        }
        g2.setColor(color);
        g2.fill(shape);
        g2.setColor(Color.black);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(shape);
        g2.setStroke(new BasicStroke(1f));
    }

    /** Bright sun with rays, for clear weather. */
    static void drawSun(Graphics2D g2, int x, int y, int size) {
        int cx = x + size / 2;
        int cy = y + size / 2;
        int r = size / 2 - 3;
        g2.setColor(SUN);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawLine(cx, y + 1, cx, y + size - 1);
        g2.drawLine(x + 1, cy, x + size - 1, cy);
        g2.drawLine(x + 2, y + 2, x + size - 2, y + size - 2);
        g2.drawLine(x + size - 2, y + 2, x + 2, y + size - 2);
        g2.fillOval(cx - r, cy - r, r * 2, r * 2);
        g2.setColor(Color.black);
        g2.drawOval(cx - r, cy - r, r * 2, r * 2);
        g2.setStroke(new BasicStroke(1f));
    }

    /** Cloud with falling drops, for the rain. */
    static void drawRainCloud(Graphics2D g2, int x, int y, int size) {
        g2.setColor(CLOUD);
        g2.fillOval(x + 1, y + 3, 8, 8);
        g2.fillOval(x + 5, y + 1, 9, 9);
        g2.fillOval(x + 9, y + 4, 7, 7);
        g2.fillRect(x + 4, y + 7, 9, 5);
        g2.setColor(RAIN);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawLine(x + 4, y + 13, x + 3, y + size);
        g2.drawLine(x + 9, y + 13, x + 8, y + size);
        g2.drawLine(x + 14, y + 13, x + 13, y + size);
        g2.setStroke(new BasicStroke(1f));
    }

    /** In a square box: horizontal wind streaks, brighter when the wind is blowing. */
    static void drawWind(Graphics2D g2, float strength, Rectangle box) {
        int x = box.x;
        int y = box.y;
        int size = box.width;
        g2.setColor(strength > 0.1f ? WIND_ACTIVE : WIND_CALM);
        g2.setStroke(new BasicStroke(2f));
        int y1 = y + 4;
        int y2 = y + size / 2 + 1;
        int y3 = y + size - 3;
        g2.drawLine(x + 1, y1, x + size - 4, y1);
        g2.drawLine(x + 3, y2, x + size - 1, y2);
        g2.drawLine(x + 1, y3, x + size - 6, y3);
        g2.setStroke(new BasicStroke(1f));
    }

    /** Small map pin for the player's tile coordinates. */
    static void drawPin(Graphics2D g2, int x, int y, int size) {
        int cx = x + size / 2;
        int[] xs = { cx, x + 3, x + size - 3 };
        int[] ys = { y + size, y + size / 2, y + size / 2 };
        g2.setColor(PIN);
        g2.fillOval(x + 3, y + 1, size - 6, size - 6);
        g2.fillPolygon(xs, ys, 3);
        g2.setColor(Color.black);
        g2.setStroke(new BasicStroke(1f));
        g2.drawOval(x + 3, y + 1, size - 6, size - 6);
        g2.setColor(Color.white);
        g2.fillOval(cx - 2, y + 4, 4, 4);
    }

    /** Crisp white arrow pointing where the player looks. */
    static void drawPlayerArrow(Graphics2D g2, Point center, Direction way, int radius) {
        int dx = way.dx() * radius;
        int dy = way.dy() * radius;
        int[] xs = { center.x + dx, center.x - dx - dy, center.x - dx + dy };
        int[] ys = { center.y + dy, center.y - dy + dx, center.y - dy - dx };
        g2.setColor(Color.white);
        g2.fillPolygon(xs, ys, xs.length);
        g2.setColor(Color.black);
        g2.setStroke(new BasicStroke(1f));
        g2.drawPolygon(xs, ys, xs.length);
    }

    /** Magenta 4-point diamond for the story goal. */
    static void drawGoal(Graphics2D g2, int x, int y, int size) {
        int cx = x + size / 2;
        int cy = y + size / 2;
        int[] xs = { cx, x + size, cx, x };
        int[] ys = { y, cy, y + size, cy };
        g2.setColor(MapColors.GOAL);
        g2.fillPolygon(xs, ys, 4);
        g2.setColor(Color.black);
        g2.setStroke(new BasicStroke(1f));
        g2.drawPolygon(xs, ys, 4);
        g2.setColor(Color.white);
        g2.fillRect(cx - 1, cy - 1, 2, 2);
    }

    /** Mini green robot head for hacked allies. */
    static void drawAlly(Graphics2D g2, int x, int y, int size) {
        int cx = x + size / 2;
        g2.setColor(Color.black);
        g2.fillRect(cx - 1, y, 2, 3);
        g2.setColor(MapColors.ALLY);
        g2.fillRect(cx - 1, y - 1, 2, 2);
        g2.setColor(Color.black);
        g2.fillRect(x + 1, y + 3, size - 2, size - 4);
        g2.setColor(MapColors.ALLY);
        g2.fillRect(x + 2, y + 4, size - 4, size - 6);
        g2.setColor(Color.black);
        g2.fillRect(x + 4, y + 6, 2, 2);
        g2.fillRect(x + size - 6, y + 6, 2, 2);
    }

    /** Mini red hostile face for enemies. */
    static void drawEnemy(Graphics2D g2, int x, int y, int size) {
        g2.setColor(Color.black);
        g2.fillRect(x + 1, y + 1, size - 2, size - 4);
        g2.fillRect(x + 3, y + size - 3, size - 6, 3);
        g2.setColor(MapColors.ENEMY);
        g2.fillRect(x + 2, y + 2, size - 4, size - 6);
        g2.fillRect(x + 4, y + size - 4, size - 8, 2);
        g2.setColor(Color.black);
        g2.fillRect(x + 4, y + 5, 2, 2);
        g2.fillRect(x + size - 6, y + 5, 2, 2);
    }

    /** Mini white person bust for villagers. */
    static void drawPerson(Graphics2D g2, int x, int y, int size) {
        int cx = x + size / 2;
        g2.setColor(Color.black);
        g2.fillOval(cx - 4, y, 8, 8);
        g2.fillRoundRect(x + 1, y + 7, size - 2, size - 7, 4, 4);
        g2.setColor(MapColors.PERSON);
        g2.fillOval(cx - 3, y + 1, 6, 6);
        g2.fillRoundRect(x + 2, y + 8, size - 4, size - 9, 3, 3);
    }

    /** Mini brown paw print for animals. */
    static void drawAnimal(Graphics2D g2, int x, int y, int size) {
        int cx = x + size / 2;
        g2.setColor(Color.black);
        g2.fillOval(cx - 4, y + 6, 8, 7);
        g2.setColor(MapColors.ANIMAL);
        g2.fillOval(cx - 3, y + 7, 6, 5);
        g2.fillOval(x + 1, y + 3, 3, 4);
        g2.fillOval(cx - 1, y + 1, 3, 4);
        g2.fillOval(x + size - 4, y + 3, 3, 4);
    }

    /** Mini gold gem for pick-up items. */
    static void drawItem(Graphics2D g2, int x, int y, int size) {
        int cx = x + size / 2;
        int cy = y + size / 2;
        int[] xs = { cx, x + size - 2, cx, x + 2 };
        int[] ys = { y + 1, cy, y + size - 1, cy };
        g2.setColor(Color.black);
        g2.drawPolygon(xs, ys, 4);
        g2.setColor(MapColors.THING);
        g2.fillPolygon(xs, ys, 4);
        g2.setColor(Color.white);
        g2.fillRect(cx - 2, cy - 2, 2, 2);
    }

    /** Mini cyan monitor with stand for save computers/terminals. */
    static void drawComputer(Graphics2D g2, int x, int y, int size) {
        int cx = x + size / 2;
        g2.setColor(Color.black);
        g2.fillRect(x, y + 1, size, size - 5);
        g2.fillRect(cx - 2, y + size - 4, 4, 3);
        g2.fillRect(cx - 4, y + size - 2, 8, 2);
        g2.setColor(MapColors.COMPUTER);
        g2.fillRect(x + 1, y + 2, size - 2, size - 7);
        g2.setColor(Color.white);
        g2.fillRect(x + 3, y + 4, 4, 2);
    }

    /** Small cyan monitor marker drawn right on the map canvas. */
    static void drawComputerMarker(Graphics2D g2, Point at) {
        g2.setColor(Color.black);
        g2.fillRect(at.x - 4, at.y - 4, 8, 7);
        g2.fillRect(at.x - 2, at.y + 3, 4, 2);
        g2.setColor(MapColors.COMPUTER);
        g2.fillRect(at.x - 3, at.y - 3, 6, 5);
    }

    /** Small pickup drawn right on the maps: red if it runs, rusty if it still needs parts. */
    static void drawTruckMarker(Graphics2D g2, Point at, boolean fixed) {
        g2.setColor(Color.white);
        g2.fillRoundRect(at.x - 9, at.y - 8, 18, 16, 5, 5);
        g2.setColor(Color.black);
        g2.fillRect(at.x - 7, at.y - 2, 14, 6);
        g2.fillRect(at.x - 2, at.y - 6, 7, 5);
        g2.setColor(fixed ? TRUCK : RUSTY_TRUCK);
        g2.fillRect(at.x - 6, at.y - 1, 12, 4);
        g2.fillRect(at.x - 1, at.y - 5, 5, 4);
        g2.setColor(Color.white);
        g2.fillRect(at.x + 1, at.y - 4, 2, 2);
        g2.setColor(Color.black);
        g2.fillOval(at.x - 5, at.y + 1, 4, 5);
        g2.fillOval(at.x + 2, at.y + 1, 4, 5);
    }

    /** Small magenta diamond marker drawn right on the map canvas. */
    static void drawGoalMarker(Graphics2D g2, Point at) {
        int[] xs = { at.x, at.x + 5, at.x, at.x - 5 };
        int[] ys = { at.y - 5, at.y, at.y + 5, at.y };
        g2.setColor(MapColors.GOAL);
        g2.fillPolygon(xs, ys, 4);
        g2.setColor(Color.black);
        g2.setStroke(new BasicStroke(1f));
        g2.drawPolygon(xs, ys, 4);
    }
}
