package domain.usecase.item;

import java.util.Locale;
import java.util.Objects;

import domain.usecase.item.gateway.ItemUser;
import domain.model.game.ItemId;
import domain.model.game.Meal;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.text.GameText;

/** Something to eat: it takes the hunger away and gives back some life. */
public class FoodUseCase extends ConsumableUseCase {

    private final Meal meal;

    /**
     * @param events the game it belongs to, not null
     * @param meal   which one, not null
     */
    public FoodUseCase(GameEvents events, Meal meal) {
        super(events);
        this.meal = Objects.requireNonNull(meal, "meal");
        name = GameText.mealName(meal);
        description = GameText.itemDescription(name, meal.mana() > 0
                ? GameText.DRINK_DESCRIPTION.with(meal.life(), meal.mana()) : GameText.FOOD_DESCRIPTION.with(meal
                .life()));
        image = Sprite.tile("objects/" + meal.item().name().toLowerCase(Locale.ROOT));
        price = meal.price();
    }

    // Not hungry and with nothing to recover it would be wasted: it stays in the inventory for later
    @Override
    protected boolean isUsefulFor(ItemUser user) {
        return user.isHungry() || user.life().current() < user.life().max()
                || meal.mana() > 0 && user.mana().current() < user.mana().max();
    }

    @Override
    protected void refuse(ItemUser user) {
        events().showDialogue(GameText.NOT_HUNGRY.text());
    }

    @Override
    protected void consume(ItemUser user) {
        user.eat();
        user.life().restore(meal.life());
        user.mana().restore(meal.mana());
        events().playSound(SoundId.GULP);
        events().showDialogue(GameText.FOOD_EATEN.formatted(name, meal.life()));
    }

    @Override
    public ItemId id() {
        return meal.item();
    }
}
