package infrastructure.drivenadapters.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;

import domain.model.game.Sprite;
import domain.model.geometry.Direction;
import domain.usecase.entity.Entity;
import domain.usecase.entity.EntityType;
import domain.usecase.view.WorldView;

/**
 * Default renderer: NPCs, monsters, items and projectiles. Draws the walking
 * frame (or the gun raised, for a monster that aims), the monster health bar, the hit / dying effects, and stars or a
 * spiral over the head of a knocked out or dizzy entity.
 */
public class CharacterRenderer implements EntityRenderer<Entity> {

    // An entity that was just hit is drawn semi-transparent
    static final float HIT_OPACITY = 0.4f;

    private static final float VISIBLE = 1f;
    // What it carries is held over its head
    private static final float LOAD_HEIGHT = 0.75f;
    private static final float INVISIBLE = 0f;
    // Health bar: drawn this many pixels above the monster, with a dark border around it
    private static final int BAR_OFFSET = 15;
    private static final int BAR_HEIGHT = 10;
    private static final int BAR_BORDER = 1;
    private static final Color HP_BAR_BACKGROUND = new Color(35, 35, 35);
    private static final Color HP_BAR_FILL = new Color(255, 0, 30);

    private static final Sprite SOLDERING_IRON = Sprite.tile("objects/soldering_iron");

    private final WorldView game;
    private final SpriteRepository sprites;
    private final Camera camera;
    private final Figure figure;

    public CharacterRenderer(WorldView game, Camera camera, SpriteRepository sprites) {
        this.game = game;
        this.sprites = sprites;
        this.camera = camera;
        this.figure = new Figure(game.dimensions().tileSize());
    }

    @Override
    public void draw(Graphics2D g2, Entity entity) {
        if (!camera.isVisible(entity)) {
            return;
        }

        int x = camera.toScreenX(entity.worldX());
        int y = camera.toScreenY(entity.worldY());
        int head = y - Figure.above(entity, game.dimensions().tileSize());

        if (entity.type() == EntityType.MONSTER && entity.isHealthBarVisible()) {
            drawHealthBar(g2, entity, x, head);
        }

        Sprites.setOpacity(g2, opacity(entity));
        drawBody(g2, entity, new Point(x, y));
        entity.carried().ifPresent(load -> g2.drawImage(sprites.image(load.image()), x,
                head - Math.round(game.dimensions().tileSize() * LOAD_HEIGHT), null));
        Sprites.setOpacity(g2, VISIBLE);
        entity.repairProgress().ifPresent(done ->
                RepairEffect.draw(g2, sprites.image(SOLDERING_IRON), new Point(x, head), done));
        if (entity.isDazed() && !entity.isDying()) {
            DazeEffect.draw(g2, entity.dazeKind(), new Point(x, head), game.dimensions().tileSize());
        }
    }

    /** People, animals and machines have one; what flies does not, nor does whoever has fallen. */
    @Override
    public void drawShadow(Graphics2D g2, Entity entity, ShadowPainter shadows) {
        boolean stands = entity.type() == EntityType.MONSTER || entity.type() == EntityType.NPC;
        if (stands && !entity.isDying() && camera.isVisible(entity)) {
            Point at = new Point(camera.toScreenX(entity.worldX()), camera.toScreenY(entity.worldY()));
            Sprite now = entity.walkFrame();
            if (entity.isTall()) {
                shadows.drawFor(g2, figure.image(now), figure.corner(now, entity.direction(), at));
            } else {
                shadows.drawFor(g2, sprites.image(now), at);
            }
        }
    }

    // A monster with its gun raised; a picture longer than a tile reaches out towards where it aims
    private void drawBody(Graphics2D g2, Entity entity, Point at) {
        if (entity.isTall()) {
            boolean aims = entity.isAttacking() && entity.hasAttackSprites();
            Sprite now = aims ? entity.attackFrame() : entity.walkFrame();
            Point corner = figure.corner(now, entity.direction(), at);
            g2.drawImage(figure.image(now), corner.x, corner.y, null);
            return;
        }
        if (!entity.isAttacking() || !entity.hasAttackSprites()) {
            g2.drawImage(sprites.image(entity.walkFrame()), at.x, at.y, null);
            return;
        }
        Sprite aim = entity.attackFrame();
        int tile = game.dimensions().tileSize();
        int x = entity.direction() == Direction.LEFT ? at.x - (aim.width() - 1) * tile : at.x;
        int y = entity.direction() == Direction.UP ? at.y - (aim.height() - 1) * tile : at.y;
        g2.drawImage(sprites.image(aim), x, y, null);
    }

    private void drawHealthBar(Graphics2D g2, Entity monster, int x, int y) {
        double pixelsPerLife = (double) game.dimensions().tileSize() / monster.life().max();

        g2.setColor(HP_BAR_BACKGROUND);
        g2.fillRect(x - BAR_BORDER, y - BAR_OFFSET - BAR_BORDER, game.dimensions().tileSize() + BAR_BORDER * 2, BAR_HEIGHT + BAR_BORDER * 2);

        g2.setColor(HP_BAR_FILL);
        g2.fillRect(x, y - BAR_OFFSET, (int) (pixelsPerLife * monster.life().current()), BAR_HEIGHT);
    }

    // Each one dies its own way, some of them blinking; entities that were just hit are see-through
    private float opacity(Entity entity) {
        if (entity.isDying()) {
            return entity.isUnseen() ? INVISIBLE : VISIBLE;
        }
        return entity.isInvincible() ? HIT_OPACITY : VISIBLE;
    }
}
