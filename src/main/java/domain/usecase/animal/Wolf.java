package domain.usecase.animal;

import java.util.stream.Stream;

import domain.model.game.Meal;
import domain.model.game.SoundId;
import domain.model.geometry.Box;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.Food;
import domain.usecase.item.Pelt;
import domain.usecase.monster.HunterBrain;
import domain.usecase.monster.HunterSenses;
import domain.usecase.monster.WanderBrain;
import domain.usecase.text.GameText;

/** A wolf: when it finds the player it howls, and the rest of the pack comes too. Badly hurt, it runs. */
public class Wolf extends Animal {

    /** The wolves this close hear the howl. */
    public static final int PACK_TILES = 12;

    private static final int SPEED = 3;
    private static final int MAX_LIFE = 10;
    private static final int ATTACK = 4;
    private static final int EXP_REWARD = 6;
    // It smells the player 7 tiles away, gives up at 14, throws nothing, runs with a fifth of its life
    private static final HunterSenses SENSES = new HunterSenses(7, 14, 0, 20);
    private static final int NEVER = Integer.MAX_VALUE;
    private static final int PELT_ONE_IN = 2;

    private final HunterBrain hunter;

    public Wolf(Surroundings game) {
        this(game, new HunterBrain(SENSES, new WanderBrain(RANDOM, NEVER)));
    }

    private Wolf(Surroundings game, HunterBrain brain) {
        super(game, brain, "animal/wolf", GameText.WOLF_NOISE);
        hunter = brain;
        name = GameText.WOLF;
        walkAt(SPEED);
        life().resetTo(MAX_LIFE);
        attack = ATTACK;
        exp = EXP_REWARD;
        solidArea = new Box(8, 18, 32, 28);
    }

    /** @return true if it is after the player */
    public boolean isHunting() {
        return hunter.isChasing();
    }

    @Override
    public void setAction() {
        boolean before = isHunting();
        super.setAction();
        if (!before && isHunting()) {
            howl();
        }
    }

    private void howl() {
        makeNoise();
        events().playSound(SoundId.HOWL);
        Stream.of(game.world().monstersHere())
                .filter(Wolf.class::isInstance).map(Wolf.class::cast)
                .filter(wolf -> wolf != this && !wolf.isDying() && senses().tilesTo(wolf) <= PACK_TILES)
                .forEach(wolf -> wolf.hunter.hurt(wolf));
    }

    @Override
    public void dropLoot() {
        dropItem(RANDOM.nextInt(PELT_ONE_IN) == 0 ? new Pelt(events()) : new Food(events(), Meal.MEAT));
    }
}
