package domain.usecase.item;

import java.util.Locale;
import java.util.Objects;

import domain.model.game.ItemId;
import domain.model.game.Meal;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.gateways.GameEvents;
import domain.usecase.text.GameText;

/** Something to eat: it gives back some life, less than a potion. */
public class Food extends Consumable {

    private final Meal meal;

    /**
     * @param events the game it belongs to, not null
     * @param meal   which one, not null
     */
    public Food(GameEvents events, Meal meal) {
        super(events);
        this.meal = Objects.requireNonNull(meal, "meal");
        name = GameText.mealName(meal);
        description = GameText.itemDescription(name, GameText.FOOD_DESCRIPTION.with(meal.life()));
        image = Sprite.tile("objects/" + meal.item().name().toLowerCase(Locale.ROOT));
        price = meal.price();
    }

    // With full life it would be wasted: it stays in the inventory for later
    @Override
    protected boolean isUsefulFor(ItemUser user) {
        return user.life().current() < user.life().max();
    }

    @Override
    protected void refuse(ItemUser user) {
        events().showDialogue(GameText.NOT_HUNGRY.text());
    }

    @Override
    protected void consume(ItemUser user) {
        user.life().restore(meal.life());
        events().playSound(SoundId.GULP);
        events().showDialogue(GameText.FOOD_EATEN.formatted(name, meal.life()));
    }

    @Override
    public ItemId id() {
        return meal.item();
    }
}
