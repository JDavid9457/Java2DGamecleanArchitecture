package infrastructure.drivenadapters.render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;

import domain.usecase.view.gateway.WorldView;
import domain.model.entity.EntityType;
import domain.model.game.Sprite;
import domain.model.geometry.Direction;
import domain.usecase.entity.EntityUseCase;

/**
 * Default renderer: NPCs, monsters, items and projectiles. Draws the walking
 * frame (or the gun raised, for a monster that aims), the monster health bar, the hit / dying effects, and stars or a
 * spiral over the head of a knocked out or dizzy entity.
 */
public class CharacterRenderer implements EntityRenderer<EntityUseCase> {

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
    public void draw(Graphics2D g2, EntityUseCase entityUseCase) {
        if (!camera.isVisible(entityUseCase)) {
            return;
        }

        int x = camera.toScreenX(entityUseCase.worldX()) + entityUseCase.shiftX();
        int y = camera.toScreenY(entityUseCase.worldY()) + entityUseCase.shiftY();
        int head = y - Figure.above(entityUseCase, game.dimensions().tileSize());

        if (entityUseCase.type() == EntityType.MONSTER && entityUseCase.isHealthBarVisible()) {
            drawHealthBar(g2, entityUseCase, x, head);
        }

        Sprites.setOpacity(g2, opacity(entityUseCase));
        drawBody(g2, entityUseCase, new Point(x, y));
        entityUseCase.carried().ifPresent(load -> g2.drawImage(sprites.image(load.image()), x,
                head - Math.round(game.dimensions().tileSize() * LOAD_HEIGHT), null));
        Sprites.setOpacity(g2, VISIBLE);
        entityUseCase.repairProgress().ifPresent(done ->
                RepairEffect.draw(g2, sprites.image(SOLDERING_IRON), new Point(x, head), done));
        if (entityUseCase.isDazed() && !entityUseCase.isDying()) {
            DazeEffect.draw(g2, entityUseCase.dazeKind(), new Point(x, head), game.dimensions().tileSize());
        }
    }

    /** People, animals and machines have one; what flies does not, nor does whoever has fallen. */
    @Override
    public void drawShadow(Graphics2D g2, EntityUseCase entityUseCase, ShadowPainter shadows) {
        boolean stands = entityUseCase.type() == EntityType.MONSTER || entityUseCase.type() == EntityType.NPC;
        if (stands && !entityUseCase.isDying() && camera.isVisible(entityUseCase)) {
            Point at = new Point(camera.toScreenX(entityUseCase.worldX()), camera.toScreenY(entityUseCase.worldY()));
            Sprite now = entityUseCase.walkFrame();
            if (entityUseCase.isTall()) {
                shadows.drawFor(g2, figure.image(now), figure.corner(now, entityUseCase.direction(), at));
            } else {
                shadows.drawFor(g2, sprites.image(now), at);
            }
        }
    }

    // A monster with its gun raised; a picture longer than a tile reaches out towards where it aims
    private void drawBody(Graphics2D g2, EntityUseCase entityUseCase, Point at) {
        if (entityUseCase.isTall()) {
            boolean aims = entityUseCase.isAttacking() && entityUseCase.hasAttackSprites();
            Sprite now = aims ? entityUseCase.attackFrame() : entityUseCase.walkFrame();
            Point corner = figure.corner(now, entityUseCase.direction(), at);
            g2.drawImage(figure.image(now), corner.x, corner.y, null);
            return;
        }
        if (!entityUseCase.isAttacking() || !entityUseCase.hasAttackSprites()) {
            g2.drawImage(sprites.image(entityUseCase.walkFrame()), at.x, at.y, null);
            return;
        }
        Sprite aim = entityUseCase.attackFrame();
        int tile = game.dimensions().tileSize();
        int x = entityUseCase.direction() == Direction.LEFT ? at.x - (aim.width() - 1) * tile : at.x;
        int y = entityUseCase.direction() == Direction.UP ? at.y - (aim.height() - 1) * tile : at.y;
        g2.drawImage(sprites.image(aim), x, y, null);
    }

    private void drawHealthBar(Graphics2D g2, EntityUseCase monster, int x, int y) {
        double pixelsPerLife = (double) game.dimensions().tileSize() / monster.life().max();

        g2.setColor(HP_BAR_BACKGROUND);
        g2.fillRect(x - BAR_BORDER, y - BAR_OFFSET - BAR_BORDER, game.dimensions().tileSize() + BAR_BORDER * 2,
                BAR_HEIGHT + BAR_BORDER * 2);

        g2.setColor(HP_BAR_FILL);
        g2.fillRect(x, y - BAR_OFFSET, (int) (pixelsPerLife * monster.life().current()), BAR_HEIGHT);
    }

    // Each one dies its own way, some of them blinking; entities that were just hit are see-through
    private float opacity(EntityUseCase entityUseCase) {
        if (entityUseCase.isDying()) {
            return entityUseCase.isUnseen() ? INVISIBLE : VISIBLE;
        }
        return entityUseCase.isInvincible() ? HIT_OPACITY : VISIBLE;
    }
}
