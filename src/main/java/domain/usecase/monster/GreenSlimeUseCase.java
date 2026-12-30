package domain.usecase.monster;

import java.util.List;

import domain.model.entity.ParticleStyle;
import domain.model.game.GameMap;
import domain.model.geometry.Box;
import domain.model.map.Region;
import domain.model.monster.HunterSenses;
import domain.model.pathfinding.GridPoint;
import domain.model.text.GameText;
import domain.usecase.entity.gateway.Surroundings;
import domain.usecase.item.BanknoteUseCase;
import domain.usecase.item.BronzeCoinUseCase;
import domain.usecase.item.ManaCrystalUseCase;
import domain.usecase.item.MedkitUseCase;
import domain.usecase.projectile.RockUseCase;

/**
 * Slow monster that wanders around and sometimes throws rocks; when the
 * player comes close it goes after them.
 */
public class GreenSlimeUseCase extends MonsterUseCase {

    private static final String GREEN_SLIME_SPRITES = "monster/greenslime";
    private static final int SPEED = 1;
    private static final int MAX_LIFE = 4;
    private static final int ATTACK = 2;
    private static final int DEFENSE = 0;
    private static final int EXP_REWARD = 2;
    private static final Box SOLID_AREA = new Box(3, 18, 42, 30);

    // One chance in this many, each frame, of throwing a rock while it wanders
    private static final int ROCK_ONE_IN = 100;
    // It notices the player 5 tiles away, gives up the chase at 9, aims its rocks up to 6 tiles
    // and runs away when it has a quarter of its life left (its last point)
    private static final HunterSenses SENSES = new HunterSenses(5, 9, 6, 25);

    // Loot: a roll from 1 to 100. Below 50 a coin, below 75 a medkit, below 100 a crystal, 100 nothing
    private static final int ROLL_SIDES = 100;
    private static final int COIN_BELOW = 40;
    private static final int BANKNOTE_BELOW = 55;
    private static final int MEDKIT_BELOW = 80;
    private static final int CRYSTAL_BELOW = 100;

    // What it turns into: big and small green drops
    private static final List<ParticleStyle> DROPS = List.of(new ParticleStyle(0x4FB84A, 11, 2, 26),
            new ParticleStyle(0x9BE58A, 6, 3, 20));

    public GreenSlimeUseCase(Surroundings game) {
        super(game, new HunterBrainUseCase(SENSES, new WanderBrainUseCase(RANDOM, ROCK_ONE_IN)));
        name = GameText.GREEN_SLIME;
        defaultSpeed = SPEED;
        speed = defaultSpeed;
        life().resetTo(MAX_LIFE);
        attack = ATTACK;
        defense = DEFENSE;
        exp = EXP_REWARD;
        projectile = new RockUseCase(game);
        solidArea = SOLID_AREA;
        look().useFrontSprites(GREEN_SLIME_SPRITES);
        useDeath(new SplashDeathUseCase(DROPS));
    }

    /** Those of the woods never come out of them, not even after the player. */
    @Override
    public boolean leavesItsGround(GridPoint here, GridPoint next) {
        return game.world().currentMap() == GameMap.WORLD.ordinal() && Region.SLIME_WOODS.contains(here)
                && !Region.SLIME_WOODS.contains(next);
    }

    @Override
    public void dropLoot() {
        int roll = RANDOM.nextInt(ROLL_SIDES) + 1;
        if (roll < COIN_BELOW) {
            dropItem(new BronzeCoinUseCase(events()));
        } else if (roll < BANKNOTE_BELOW) {
            dropItem(new BanknoteUseCase(events()));
        } else if (roll < MEDKIT_BELOW) {
            dropItem(new MedkitUseCase(events()));
        } else if (roll < CRYSTAL_BELOW) {
            dropItem(new ManaCrystalUseCase(events()));
        }
    }
}
