package domain.usecase.entity;

import java.util.List;

import domain.model.entity.EntityType;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.model.text.gateway.WordingRepository;
import domain.model.trade.TradeOption;
import domain.usecase.entity.gateway.Surroundings;

/** Someone who buys and sells: talking to them opens the trade. What they sell is in their inventory. */
public abstract class TraderUseCase extends EntityUseCase {

    private static final int STEPS = 8;
    private static final Box SOLID_AREA = new Box(8, 16, 32, 32);

    /**
     * @param game     the place, not null
     * @param sprites  their pictures, not null
     * @param greeting what they say before trading, not null
     */
    protected TraderUseCase(Surroundings game, String sprites, WordingRepository greeting) {
        super(game);
        type = EntityType.NPC;
        direction = Direction.DOWN;
        speed = 1;
        solidArea = SOLID_AREA;
        look().useFigureSprites(sprites, STEPS);
        dialogues = greeting::lines;
    }

    /** @return what can be done with them, in order; the first is to buy and the last to leave */
    public List<TradeOption> options() {
        return List.of(TradeOption.BUY, TradeOption.SELL, TradeOption.LEAVE);
    }

    /** Greets the player and opens the trade with them. */
    @Override
    public void speak() {
        super.speak();
        game.openTradeWith(this);
    }
}
