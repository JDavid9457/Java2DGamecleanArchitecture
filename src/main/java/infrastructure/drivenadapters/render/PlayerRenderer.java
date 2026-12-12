package infrastructure.drivenadapters.render;

import java.awt.Graphics2D;

import domain.model.game.Sprite;
import domain.model.geometry.Direction;
import domain.usecase.GameContext;
import domain.usecase.entity.Entity;

/** The player is always drawn at the center of the screen. */
public class PlayerRenderer implements EntityRenderer {

    private final GameContext game;
    private final SpriteRepository sprites;

    public PlayerRenderer(GameContext game, SpriteRepository sprites) {
        this.game = game;
        this.sprites = sprites;
    }

    @Override
    public void draw(Graphics2D g2, Entity entity) {
        int x = game.player().screenX;
        int y = game.player().screenY;
        Sprite sprite = Sprites.walkFrame(entity);

        if (entity.attacking) {
            sprite = Sprites.attackFrame(entity);
            // Attack images facing up or left are twice as big towards that side
            if (entity.direction == Direction.UP) {
                y -= game.dimensions.tileSize();
            } else if (entity.direction == Direction.LEFT) {
                x -= game.dimensions.tileSize();
            }
        }

        Sprites.setOpacity(g2, entity.invincible ? CharacterRenderer.HIT_OPACITY : 1f);
        g2.drawImage(sprites.image(sprite), x, y, null);
        Sprites.setOpacity(g2, 1f);
    }
}
