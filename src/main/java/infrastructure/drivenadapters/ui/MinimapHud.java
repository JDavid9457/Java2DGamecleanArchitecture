package infrastructure.drivenadapters.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;

import domain.model.geometry.Direction;
import domain.usecase.animal.PetUseCase;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.object.WorldObjectUseCase;
import domain.usecase.vehicle.TruckUseCase;
import domain.usecase.view.gateway.ScreenView;

import infrastructure.drivenadapters.render.SpriteRepository;

/**
 * A round map in the bottom right corner, with the player in the middle: the
 * ground that has been seen and, on it, enemies (red), people (white), things
 * to pick up (yellow), computers (light blue) and the player's robots (green),
 * which are also shown on its edge when they are farther away, and so is the truck.
 */
public class MinimapHud {

    private static final int RADIUS = 74;
    private static final int MARGIN = 16;
    private static final int DOT = 6;
    private static final int RING = 4;
    private static final int ARROW = 6;
    private static final Color FRAME = new Color(20, 22, 28);

    private final ScreenView game;
    private final MinimapGround ground;

    /**
     * @param game    what to draw, not null
     * @param sprites the pictures of the tiles, not null
     */
    public MinimapHud(ScreenView game, SpriteRepository sprites) {
        this.game = game;
        this.ground = new MinimapGround(game, sprites, RADIUS);
    }

    public void draw(Graphics2D g2) {
        Point center = new Point(game.dimensions().screenWidth() - MARGIN - RADIUS,
                game.dimensions().screenHeight() - MARGIN - RADIUS);
        Shape circle = new Ellipse2D.Double(center.x - RADIUS, center.y - RADIUS, RADIUS * 2.0, RADIUS * 2.0);
        Shape before = g2.getClip();
        g2.clip(circle);
        ground.draw(g2, center);
        drawDots(g2, center);
        drawTruck(g2, center);
        drawGoal(g2, center);
        g2.setClip(before);
        Object smooth = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(FRAME);
        g2.setStroke(new BasicStroke(RING));
        g2.draw(circle);
        drawPlayer(g2, center);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, smooth == null
                ? RenderingHints.VALUE_ANTIALIAS_DEFAULT : smooth);
    }

    private void drawDots(Graphics2D g2, Point center) {
        for (ItemUseCase itemUseCase : game.world().objectsHere()) {
            drawIfSeen(g2, center, itemUseCase, itemUseCase != null && itemUseCase.isSolid() ? MapColors.COMPUTER
                    : MapColors.THING);
        }
        for (EntityUseCase person : game.world().npcsHere()) {
            drawIfSeen(g2, center, person, person instanceof PetUseCase ? MapColors.ANIMAL : MapColors.PERSON);
        }
        for (EntityUseCase monster : game.world().monstersHere()) {
            if (monster != null && monster.isOnPlayersSide()) {
                drawDot(g2, onTheEdgeIfFar(center, onMap(center, monster)), MapColors.ALLY);
            } else {
                drawIfSeen(g2, center, monster, monster == null || monster.isHostile() ? MapColors.ENEMY
                        : MapColors.ANIMAL);
            }
        }
    }

    // Where it was left: on the edge of the map if it is far
    private void drawTruck(Graphics2D g2, Point center) {
        TruckUseCase.in(game.world()).filter(truck -> !game.player().isDriving())
                .ifPresent(truck -> MapIcons.drawTruckMarker(g2, onTheEdgeIfFar(center, onMap(center, truck)),
                        game.truck().isFixed()));
    }

    // Where the story goes on: on the edge of the map if it is far
    private void drawGoal(Graphics2D g2, Point center) {
        int tile = game.dimensions().tileSize();
        game.guide().target().filter(goal -> goal.map() == game.world().currentMap()).ifPresent(goal -> {
            Point dot = new Point(center.x + (goal.col() * tile - game.player().worldX()) * MinimapGround.SCALE / tile,
                    center.y + (goal.row() * tile - game.player().worldY()) * MinimapGround.SCALE / tile);
            drawDot(g2, onTheEdgeIfFar(center, dot), MapColors.GOAL);
        });
    }

    private void drawIfSeen(Graphics2D g2, Point center, WorldObjectUseCase thing, Color color) {
        if (thing != null && isSeen(thing)) {
            drawDot(g2, onMap(center, thing), color);
        }
    }

    private boolean isSeen(WorldObjectUseCase thing) {
        int tile = game.dimensions().tileSize();
        return game.explored().isExplored(game.world().currentMap(), (thing.worldX() + tile / 2) / tile,
                (thing.worldY() + tile / 2) / tile);
    }

    private Point onMap(Point center, WorldObjectUseCase thing) {
        int tile = game.dimensions().tileSize();
        return new Point(center.x + (thing.worldX() - game.player().worldX()) * MinimapGround.SCALE / tile,
                center.y + (thing.worldY() - game.player().worldY()) * MinimapGround.SCALE / tile);
    }

    private static Point onTheEdgeIfFar(Point center, Point dot) {
        double far = center.distance(dot);
        int most = RADIUS - DOT;
        if (far <= most) {
            return dot;
        }
        return new Point(center.x + (int) ((dot.x - center.x) * most / far),
                center.y + (int) ((dot.y - center.y) * most / far));
    }

    private static void drawDot(Graphics2D g2, Point at, Color color) {
        g2.setColor(Color.black);
        g2.fillRect(at.x - DOT / 2 - 1, at.y - DOT / 2 - 1, DOT + 2, DOT + 2);
        g2.setColor(color);
        g2.fillRect(at.x - DOT / 2, at.y - DOT / 2, DOT, DOT);
    }

    // An arrow that points where the player looks
    private void drawPlayer(Graphics2D g2, Point center) {
        Direction way = game.player().direction();
        int dx = way.dx() * ARROW;
        int dy = way.dy() * ARROW;
        int[] xs = { center.x + dx, center.x - dx - dy, center.x - dx + dy };
        int[] ys = { center.y + dy, center.y - dy + dx, center.y - dy - dx };
        g2.setColor(Color.white);
        g2.fillPolygon(xs, ys, xs.length);
        g2.setColor(Color.black);
        g2.setStroke(new BasicStroke(1));
        g2.drawPolygon(xs, ys, xs.length);
    }
}
