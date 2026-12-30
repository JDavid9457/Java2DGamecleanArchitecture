package infrastructure.drivenadapters.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.Deque;

import domain.usecase.view.gateway.WorldView;
import domain.model.game.Sprite;
import domain.model.geometry.Direction;
import domain.usecase.entity.EntityUseCase;
import domain.usecase.entity.PlayerUseCase;

/**
 * The player is always drawn at the center of the screen. With the shield up
 * (Space) they stand still and the shield in hand is drawn in front of them,
 * on the side they face; facing up, it peeks over their head from behind.
 * A tool that is too hot (the chainsaw) has a little flame by their hand.
 * With a speed tonic, see-through copies of them trail behind as they run.
 * In the water only their head and shoulders are seen.
 */
public class PlayerRenderer implements EntityRenderer<PlayerUseCase> {

    // Size of the raised shield, and how far down the body it is held, as parts of a tile
    private static final float SHIELD_SIZE = 0.6f;
    private static final float SHIELD_HEIGHT = 0.18f;
    private static final float SHIELD_HEIGHT_UP = -0.6f;
    // How far the shield sticks out past the body when facing left or right
    private static final float SHIELD_OUT = 0.1f;
    // The flame of a hot tool: half a tile, by the hand on the side they face
    private static final float FLAME_SIZE = 0.5f;
    private static final float FLAME_HEIGHT = 0.1f;

    private final WorldView game;
    private final SpriteRepository sprites;
    private final Figure figure;
    private final SwimmingLook swimming;
    private long frames;
    // Where the player was in the last frames, for the speed trail
    private final Deque<Point> trail = new ArrayDeque<>();
    // Where the mouth is in the pictures, in their pixels
    private static final int PIXELS_IN_A_TILE = 24;
    private static final int CIGARETTE_LENGTH = 4;
    private static final int MOUTH_LEFT = 5;
    private static final int MOUTH_RIGHT = 15;
    private static final int MOUTH_FRONT = 12;
    private static final int MOUTH_HEIGHT = 1;
    private static final Sprite WRENCH = Sprite.tile("objects/wrench");
    private static final double WRENCH_SWING = 45;
    private static final double WRENCH_SPEED = 0.12;
    private static final int WORK_BAR_RAISE = 28;
    private static final int WORK_BAR_HEIGHT = 8;
    private static final Color WORK_BAR = new Color(255, 200, 60);
    private static final Color EMBER = new Color(255, 110, 30);
    private static final int TRAIL_LENGTH = 9;
    private static final int[] GHOSTS = { 4, 8 };
    private static final float[] GHOST_OPACITY = { 0.35f, 0.15f };

    public PlayerRenderer(WorldView game, SpriteRepository sprites) {
        this.game = game;
        this.sprites = sprites;
        this.figure = new Figure(game.dimensions().tileSize());
        this.swimming = new SwimmingLook(figure, game.dimensions().tileSize());
    }

    @Override
    public void draw(Graphics2D g2, PlayerUseCase entity) {
        if (entity.isDriving()) {
            return; // Inside the vehicle, which is drawn on its own
        }
        if (game.player().isSwimming()) {
            drawSwimming(g2, entity, new Point(game.player().screenX, game.player().screenY));
        } else {
            drawOnLand(g2, entity);
            drawFlameIfHot(g2, entity.direction());
            drawCigarette(g2, entity);
            drawWork(g2, entity);
        }
    }

    /** Neither at the wheel nor in the water. */
    @Override
    public void drawShadow(Graphics2D g2, PlayerUseCase entity, ShadowPainter shadows) {
        if (!entity.isDriving() && !entity.isSwimming()) {
            Sprite sprite = entity.walkFrame();
            shadows.drawFor(g2, figure.image(sprite),
                    figure.corner(sprite, entity.direction(), new Point(entity.screenX, entity.screenY)));
        }
    }

    private void drawOnLand(Graphics2D g2, EntityUseCase entity) {
        boolean shieldUp = game.player().guard().isUp() && !entity.isAttacking();
        Sprite sprite = shieldUp ? entity.standingFrame() : entity.walkFrame();
        if (entity.isAttacking()) {
            sprite = entity.attackFrame();
        }
        Point at = figure.corner(sprite, entity.direction(), new Point(game.player().screenX, game.player().screenY));

        drawSpeedTrail(g2, sprite, at);
        Sprites.setOpacity(g2, entity.isInvincible() ? CharacterRenderer.HIT_OPACITY : 1f);
        boolean shieldBehind = shieldUp && entity.direction() == Direction.UP;
        if (shieldBehind) {
            drawShield(g2, entity.direction());
        }
        g2.drawImage(figure.image(sprite), at.x, at.y, null);
        if (shieldUp && !shieldBehind) {
            drawShield(g2, entity.direction());
        }
        Sprites.setOpacity(g2, 1f);
    }

    // Front crawl, or treading water
    private void drawSwimming(Graphics2D g2, PlayerUseCase entity, Point at) {
        frames++;
        Sprites.setOpacity(g2, entity.isInvincible() ? CharacterRenderer.HIT_OPACITY : 1f);
        Point place = new Point(entity.worldX(), entity.worldY());
        swimming.draw(g2, new SwimmingLook.Swimmer(entity.direction(), place), at, frames);
        Sprites.setOpacity(g2, 1f);
    }

    // See-through copies where the player was a few frames ago (only while the tonic works)
    private void drawSpeedTrail(Graphics2D g2, Sprite sprite, Point screen) {
        PlayerUseCase playerUseCase = game.player();
        trail.addFirst(new Point(playerUseCase.worldX(), playerUseCase.worldY()));
        while (trail.size() > TRAIL_LENGTH) {
            trail.removeLast();
        }
        if (!playerUseCase.haste().isActive()) {
            return;
        }
        Point[] past = trail.toArray(new Point[0]);
        for (int ghost = 0; ghost < GHOSTS.length; ghost++) {
            if (GHOSTS[ghost] < past.length) {
                Point then = past[GHOSTS[ghost]];
                Sprites.setOpacity(g2, GHOST_OPACITY[ghost]);
                g2.drawImage(figure.image(sprite), screen.x + then.x - playerUseCase.worldX(),
                        screen.y + then.y - playerUseCase.worldY(), null);
            }
        }
        Sprites.setOpacity(g2, 1f);
    }

    // The wrench goes up and down in front of the player, under a bar of how much is done
    private void drawWork(Graphics2D g2, PlayerUseCase playerUseCase) {
        if (!playerUseCase.work().isActive()) {
            return;
        }
        int tile = game.dimensions().tileSize();
        int centerX = playerUseCase.screenX + tile / 2 + playerUseCase.direction().dx() * tile / 2;
        int centerY = playerUseCase.screenY + tile / 2 + playerUseCase.direction().dy() * tile / 2;
        double swing = Math.toRadians(WRENCH_SWING) * Math.sin(frames * WRENCH_SPEED);
        AffineTransform before = g2.getTransform();
        g2.rotate(swing, centerX, centerY);
        g2.drawImage(sprites.image(WRENCH), centerX - tile / 2, centerY - tile / 2, null);
        g2.setTransform(before);
        g2.setColor(Color.black);
        g2.fillRect(playerUseCase.screenX - 1, playerUseCase.screenY - WORK_BAR_RAISE - 1, tile + 2, WORK_BAR_HEIGHT
                + 2);
        g2.setColor(WORK_BAR);
        g2.fillRect(playerUseCase.screenX, playerUseCase.screenY - WORK_BAR_RAISE,
                (int) Math.round(tile * playerUseCase.work().progress()), WORK_BAR_HEIGHT);
    }

    // In the mouth, with the ember alight; it is not seen from behind
    private void drawCigarette(Graphics2D g2, PlayerUseCase playerUseCase) {
        Direction facing = playerUseCase.direction();
        if (!playerUseCase.intoxication().isSmoking() || facing == Direction.UP) {
            return;
        }
        int pixel = game.dimensions().tileSize() / PIXELS_IN_A_TILE;
        int length = CIGARETTE_LENGTH * pixel;
        int mouth = switch (facing) {
            case LEFT -> MOUTH_LEFT;
            case RIGHT -> MOUTH_RIGHT;
            default -> MOUTH_FRONT;
        };
        int x = playerUseCase.screenX + mouth * pixel;
        int y = playerUseCase.screenY + MOUTH_HEIGHT * pixel;
        g2.setColor(Color.white);
        g2.fillRect(x, y, length, pixel);
        g2.setColor(EMBER);
        g2.fillRect(facing == Direction.LEFT ? x : x + length - pixel, y, pixel, pixel);
    }

    private void drawFlameIfHot(Graphics2D g2, Direction facing) {
        frames++;
        if (!game.player().equipment().weapon().isHot()) {
            return;
        }
        int tile = game.dimensions().tileSize();
        int size = Math.round(tile * FLAME_SIZE);
        int x = game.player().screenX + (facing == Direction.LEFT ? -size / 2 : tile - size / 2);
        int y = game.player().screenY + Math.round(tile * FLAME_HEIGHT);
        g2.drawImage(sprites.image(Flame.at(frames)), x, y, size, size, null);
    }

    private void drawShield(Graphics2D g2, Direction facing) {
        int tile = game.dimensions().tileSize();
        int size = Math.round(tile * SHIELD_SIZE);
        int out = Math.round(tile * SHIELD_OUT);
        int x = game.player().screenX;
        int y = game.player().screenY + Math.round(tile * (facing == Direction.UP ? SHIELD_HEIGHT_UP : SHIELD_HEIGHT));
        switch (facing) {
            case LEFT:
                x -= out;
                break;
            case RIGHT:
                x += tile - size + out;
                break;
            default:
                x += (tile - size) / 2;
                break;
        }
        BufferedImage shield = sprites.image(game.player().equipment().shield().image());
        g2.drawImage(shield, x, y, size, size, null);
    }
}
