package domain.usecase.entity;

import java.util.List;

import domain.model.geometry.Box;
import domain.model.geometry.Direction;

/** Someone who buys and sells: talking to them opens the trade. What they sell is in their inventory. */
public abstract class Trader extends Entity {

    private static final int STEPS = 8;
    private static final Box SOLID_AREA = new Box(8, 16, 32, 32);

    /**
     * @param game     the place, not null
     * @param sprites  their pictures, not null
     * @param greeting what they say before trading, not null
     */
    protected Trader(Surroundings game, String sprites, String greeting) {
        super(game);
        type = EntityType.NPC;
        direction = Direction.DOWN;
        speed = 1;
        solidArea = SOLID_AREA;
        useFigureSprites(sprites, STEPS);
        dialogues = List.of(greeting);
    }

    /** Greets the player and opens the trade with them. */
    @Override
    public void speak() {
        super.speak();
        game.openTradeWith(this);
    }
}
