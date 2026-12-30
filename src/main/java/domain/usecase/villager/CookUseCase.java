package domain.usecase.villager;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.Meal;
import domain.model.geometry.Direction;
import domain.model.text.GameText;
import domain.usecase.entity.TraderUseCase;
import domain.usecase.item.FoodUseCase;
import domain.usecase.item.LiquorUseCase;

/** Doña Berta, who runs the restaurant of the fenced town: she sells what she cooks, and buys what is hunted. */
public class CookUseCase extends TraderUseCase {

    private static final String SPRITES = "npc/cook";

    /** @param game the place, not null */
    public CookUseCase(Surroundings game) {
        super(game, SPRITES, GameText.COOK_GREETING);
        name = GameText.COOK;
        for (Meal meal : new Meal[] { Meal.AREPA, Meal.EMPANADA, Meal.STEW, Meal.JUICE, Meal.EGG, Meal.MEAT }) {
            inventory().add(new FoodUseCase(events(), meal));
        }
        inventory().add(new LiquorUseCase(events()));
    }

    /** She does not leave the counter. */
    @Override
    public void setAction() {
        standStill = true;
        face(Direction.DOWN);
    }
}
