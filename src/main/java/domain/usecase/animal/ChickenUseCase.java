package domain.usecase.animal;

import java.util.stream.Stream;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.ItemId;
import domain.model.game.Meal;
import domain.model.game.SoundId;
import domain.model.geometry.Box;
import domain.model.text.GameText;
import domain.usecase.item.FoodUseCase;

/** A hen of the village: now and then it lays an egg, and at night it goes to roost. */
public class ChickenUseCase extends ShyAnimalUseCase {

    /** It lays an egg every this many frames, unless there are {@link #MOST_EGGS} lying about. */
    public static final int LAY_EVERY = 45 * 60;
    /** The most eggs that lie on a map before hens stop laying. */
    public static final int MOST_EGGS = 3;

    private static final Nature NATURE = new Nature(1.6, 1, 3);
    private static final int MAX_LIFE = 2;
    private static final int EXP_REWARD = 1;
    // It is heard only from this close
    private static final int HEARD_TILES = 7;

    private int framesToLay;

    public ChickenUseCase(Surroundings game) {
        super(game, NATURE, "animal/chicken", GameText.CHICKEN_NOISE);
        name = GameText.CHICKEN;
        life().resetTo(MAX_LIFE);
        exp = EXP_REWARD;
        solidArea = new Box(12, 24, 24, 22);
        framesToLay = LAY_EVERY / 2 + RANDOM.nextInt(LAY_EVERY / 2);
    }

    @Override
    public void setAction() {
        super.setAction();
        framesToLay--;
        if (framesToLay <= 0) {
            framesToLay = LAY_EVERY;
            layAnEgg();
        }
    }

    private void layAnEgg() {
        long eggs = Stream.of(game.world().objectsHere()).filter(item -> item != null
                && item.id() == ItemId.EGG).count();
        if (eggs >= MOST_EGGS) {
            return;
        }
        dropItem(new FoodUseCase(events(), Meal.EGG));
        if (senses().tilesToPlayer() <= HEARD_TILES) {
            makeNoise();
            events().playSound(SoundId.CLUCK);
        }
    }

    /** It lives with people. */
    @Override
    public boolean staysOutOfRefuges() {
        return false;
    }

    @Override
    public boolean comesOutAtNight() {
        return false;
    }

    @Override
    public void dropLoot() {
        dropItem(new FoodUseCase(events(), Meal.MEAT));
    }
}
