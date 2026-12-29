package domain.usecase.animal;

import domain.model.game.Meal;
import domain.model.geometry.Box;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Food;
import domain.usecase.text.GameText;

/** A deer: it runs faster than the player walks, so it takes a shot, or silent boots, to hunt it. */
public class Deer extends ShyAnimal {

    private static final Nature NATURE = new Nature(5, 1, 5);
    private static final int MAX_LIFE = 6;
    private static final int EXP_REWARD = 2;
    private static final int PIECES = 2;

    public Deer(Surroundings game) {
        super(game, NATURE, "animal/deer", GameText.DEER_NOISE);
        name = GameText.DEER;
        life().resetTo(MAX_LIFE);
        exp = EXP_REWARD;
        solidArea = new Box(8, 18, 32, 28);
    }

    @Override
    public void dropLoot() {
        Food meat = new Food(events(), Meal.MEAT);
        meat.setAmount(PIECES);
        dropItem(meat);
    }
}
