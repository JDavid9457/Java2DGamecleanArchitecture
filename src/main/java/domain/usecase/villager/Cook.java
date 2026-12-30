package domain.usecase.villager;

import domain.model.game.Meal;
import domain.model.geometry.Direction;
import domain.usecase.entity.Surroundings;
import domain.usecase.entity.Trader;
import domain.usecase.item.Food;
import domain.usecase.item.Liquor;
import domain.usecase.text.GameText;

/** Doña Berta, who runs the restaurant of the fenced town: she sells what she cooks, and buys what is hunted. */
public class Cook extends Trader {

    private static final String SPRITES = "npc/cook";

    /** @param game the place, not null */
    public Cook(Surroundings game) {
        super(game, SPRITES, GameText.COOK_GREETING);
        name = GameText.COOK;
        for (Meal meal : new Meal[] { Meal.AREPA, Meal.EMPANADA, Meal.STEW, Meal.JUICE, Meal.EGG, Meal.MEAT }) {
            inventory().add(new Food(events(), meal));
        }
        inventory().add(new Liquor(events()));
    }

    /** She does not leave the counter. */
    @Override
    public void setAction() {
        standStill = true;
        face(Direction.DOWN);
    }
}
