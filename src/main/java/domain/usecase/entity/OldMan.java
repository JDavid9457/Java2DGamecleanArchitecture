package domain.usecase.entity;

import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.usecase.GameContext;
import domain.usecase.text.GameText;

/** Walks around at random; after talking to him he follows the player. */
public class OldMan extends Entity {

    private static final String OLDMAN_SPRITES = "npc/oldman";
    private static final Box SOLID_AREA = new Box(8, 16, 32, 32);

    public OldMan(GameContext game) {
        super(game);
        type = EntityType.NPC;
        direction = Direction.DOWN;
        speed = 1;
        solidArea = SOLID_AREA;
        useWalkSprites(OLDMAN_SPRITES);
        dialogues = GameText.OLD_MAN_DIALOGUES;
    }

    @Override
    public void setAction() {
        if (onPath) {
            followPlayer();
        } else {
            wanderRandomly();
        }
    }

    private void followPlayer() {
        int goalCol = game.player().solidBoxInWorld().x() / game.dimensions.tileSize();
        int goalRow = game.player().solidBoxInWorld().y() / game.dimensions.tileSize();
        searchPath(goalCol, goalRow);
    }

    @Override
    public void speak() {
        super.speak();
        onPath = true;
    }
}
