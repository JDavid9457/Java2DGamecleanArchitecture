package domain.usecase.monster;

import java.util.List;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.model.item.Rounds;
import domain.model.monster.HunterSenses;
import domain.model.text.GameText;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.AmmoBoxUseCase;
import domain.usecase.item.AxeUseCase;
import domain.usecase.item.BanknoteUseCase;
import domain.usecase.item.BronzeCoinUseCase;
import domain.usecase.item.CashBundleUseCase;
import domain.usecase.item.CigaretteUseCase;
import domain.usecase.item.FlashlightUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.LiquorUseCase;
import domain.usecase.item.MedkitUseCase;
import domain.usecase.item.MolotovPackUseCase;
import domain.usecase.item.MushroomUseCase;
import domain.usecase.item.RedPotionUseCase;
import domain.usecase.item.RoundsBoxUseCase;

/**
 * Quick and greedy: it goes after the player and, when it lands a hit, steals
 * some of their money and runs off with it. Beat it: it falls to the ground
 * and all it took flies around it.
 */
public class BanditUseCase extends MonsterUseCase {

    private static final int STEPS = 8;
    /** The most it takes in one go. */
    public static final int MOST_STOLEN = 50;

    private static final String SPRITES = "monster/bandit";
    private static final Sprite FALLEN = Sprite.tile("monster/bandit_fallen");
    private static final int SPEED = 3;
    private static final int MAX_LIFE = 6;
    private static final int ATTACK = 1;
    private static final int DEFENSE = 0;
    private static final int EXP_REWARD = 5;
    private static final Box SOLID_AREA = new Box(10, 16, 28, 30);
    // It spots the player 6 tiles away, gives up at 12, throws nothing, never flees while hunting
    private static final HunterSenses SENSES = new HunterSenses(6, 12, 0, 0);
    // With the money, it runs until it is this far from the player
    private static final double SAFE_TILES = 12;
    // How far from it the stolen money lands, in pixels
    private static final int SCATTER = 36;
    private static final int NEVER = Integer.MAX_VALUE;
    // It steals in $5 coins and $20 bills, which it drops when beaten
    private static final int COIN = 5;
    private static final int BILL = 20;
    // What it carries besides what it stole; one in six also carries $200 to $1000 in $100 wads
    private static final LootTableUseCase LOOT = new LootTableUseCase()
            .add(3, BronzeCoinUseCase::new)
            .add(3, LootTableUseCase.money(BanknoteUseCase::new, 2, 1, RANDOM))
            .add(2, RedPotionUseCase::new)
            .add(2, AmmoBoxUseCase::new)
            .add(2, MedkitUseCase::new)
            .add(1, FlashlightUseCase::new)
            .add(2, MolotovPackUseCase::new)
            .add(1, AxeUseCase::new)
            .add(3, LiquorUseCase::new)
            .add(1, LootTableUseCase.several(CigaretteUseCase::new, 3))
            .add(1, MushroomUseCase::new)
            .add(2, events -> new RoundsBoxUseCase(events, Rounds.SHELLS))
            .add(1, events -> new RoundsBoxUseCase(events, Rounds.INCENDIARY))
            .jackpot(6, LootTableUseCase.money(CashBundleUseCase::new, 5, 2, RANDOM));

    private int stolen;

    public BanditUseCase(Surroundings game) {
        super(game, new ThiefBrainUseCase(new HunterBrainUseCase(SENSES, new WanderBrainUseCase(RANDOM, NEVER)),
                SAFE_TILES));
        name = GameText.BANDIT;
        defaultSpeed = SPEED;
        speed = defaultSpeed;
        life().resetTo(MAX_LIFE);
        attack = ATTACK;
        defense = DEFENSE;
        exp = EXP_REWARD;
        solidArea = SOLID_AREA;
        look().useFigureSprites(SPRITES, STEPS);
        useDeath(new CoinShowerDeathUseCase(FALLEN));
    }

    /** @return the money it carries, stolen from the player */
    public int stolen() {
        return stolen;
    }

    @Override
    public boolean carriesLoot() {
        return stolen > 0;
    }

    // A hit that lands takes up to $50, in whole $5 coins; it only steals once
    @Override
    public void landedHitOn(PlayerUseCase playerUseCase) {
        if (carriesLoot()) {
            return;
        }
        int coins = playerUseCase.wallet().coins();
        int take = Math.min(MOST_STOLEN, coins - coins % COIN);
        if (take == 0) {
            return;
        }
        playerUseCase.wallet().spend(take);
        stolen = take;
        events().playSound(SoundId.COIN);
        events().showMessage(GameText.MONEY_STOLEN.formatted(take));
        speech().say(GameText.BANDIT_STOLE.text());
    }

    // Gives back what it stole, in bills and coins scattered around it, and leaves what it carried
    @Override
    public void dropLoot() {
        int left = stolen;
        int pieces = 0;
        for (; left >= BILL; left -= BILL) {
            scatter(new BanknoteUseCase(events()), pieces++);
        }
        for (; left >= COIN; left -= COIN) {
            scatter(new BronzeCoinUseCase(events()), pieces++);
        }
        dropFrom(LOOT);
    }

    // Each piece to another side, unless there is a wall there
    private void scatter(ItemUseCase money, int piece) {
        dropItem(money);
        Direction side = Direction.values()[piece % Direction.values().length];
        int tile = game.dimensions().tileSize();
        int x = worldX + side.dx() * SCATTER;
        int y = worldY + side.dy() * SCATTER;
        int col = (x + tile / 2) / tile;
        int row = (y + tile / 2) / tile;
        if (!game.tileMap().isSolid(game.world().currentMap(), col, row)) {
            money.moveTo(x, y);
        }
    }

    @Override
    protected List<String> battleCries() {
        return GameText.BANDIT_LINES.lines();
    }
}
