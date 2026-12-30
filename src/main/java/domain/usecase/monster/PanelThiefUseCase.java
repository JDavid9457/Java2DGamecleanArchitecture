package domain.usecase.monster;

import java.util.List;
import java.util.Optional;

import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.geometry.Box;
import domain.model.pathfinding.GridPoint;
import domain.model.text.StoryText;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.BanknoteUseCase;
import domain.usecase.item.ItemBagUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.RedPotionUseCase;
import domain.usecase.item.SolarPanelUseCase;

/**
 * He runs to the player, snatches the solar panel from them and sprints to a
 * hideout with it on his back. There he runs out of breath: from then on the
 * player is faster than him. Beaten, he drops the panel.
 */
public class PanelThiefUseCase extends MonsterUseCase {

    /** While he is fresh: faster than the player. */
    public static final int SPRINT = 5;
    /** Out of breath: slower than the player. */
    public static final int TIRED = 3;

    private static final int STEPS = 8;
    private static final String SPRITES = "monster/thief";
    private static final String LOADED_SPRITES = "monster/thief_loot";
    private static final Sprite FALLEN = Sprite.tile("monster/thief_fallen");
    private static final int MAX_LIFE = 8;
    private static final int ATTACK = 1;
    private static final int EXP_REWARD = 8;
    private static final Box SOLID_AREA = new Box(10, 16, 28, 30);
    private static final double ARM_TILES = 1.5;
    // One of the bills of $20
    private static final int REWARD_BILLS = 1;

    private final HideoutBrainUseCase hideouts;
    private boolean loaded;

    /**
     * @param game     the place, not null
     * @param hideouts tiles where he hides once he has the panel, at least two
     */
    public PanelThiefUseCase(Surroundings game, List<GridPoint> hideouts) {
        this(game, new HideoutBrainUseCase(hideouts));
    }

    private PanelThiefUseCase(Surroundings game, HideoutBrainUseCase hideouts) {
        super(game, new ThiefBrainUseCase(PanelThiefUseCase::approach, hideouts));
        this.hideouts = hideouts;
        name = StoryText.THIEF;
        run(SPRINT);
        life().resetTo(MAX_LIFE);
        attack = ATTACK;
        defense = 0;
        exp = EXP_REWARD;
        solidArea = SOLID_AREA;
        look().useFigureSprites(SPRITES, STEPS);
        useDeath(new LyingDeathUseCase(FALLEN));
    }

    @Override
    public void setAction() {
        if (!loaded && senses().tilesToPlayer() <= ARM_TILES && !game.player().isDriving()) {
            snatch(game.player());
        } else if (loaded && hideouts.isOutOfBreath() && defaultSpeed != TIRED) {
            run(TIRED);
        }
        super.setAction();
    }

    // He waits outside for whoever is in a refuge
    private static void approach(MonsterUseCase thief) {
        if (thief.isPlayerSheltered()) {
            thief.holdStill();
        } else {
            thief.chasePlayer();
        }
    }

    /** After the panel he goes up to the very gate of the town, though never through it. */
    @Override
    public boolean staysOutOfRefuges() {
        return loaded;
    }

    private void run(int pace) {
        defaultSpeed = pace;
        speed = pace;
    }

    private void snatch(PlayerUseCase playerUseCase) {
        Optional<ItemUseCase> panel = playerUseCase.inventory().items().stream()
                .filter(item -> item.id() == ItemId.SOLAR_PANEL).findFirst();
        panel.ifPresent(item -> {
            ItemBagUseCase.takeOne(playerUseCase.inventory(), item);
            carryPanel();
            events().playSound(SoundId.RECEIVE_DAMAGE);
            speech().say(StoryText.THIEF_TAUNT.text());
        });
    }

    /** He has a panel on his back from now on. */
    public void carryPanel() {
        loaded = true;
        look().useFigureSprites(LOADED_SPRITES, STEPS);
    }

    /** @return true if he has the panel */
    @Override
    public boolean carriesLoot() {
        return loaded;
    }

    /** Until he shows what he is after, nobody takes him for an enemy. */
    @Override
    public boolean isHostile() {
        return loaded;
    }

    @Override
    public boolean canBeShot() {
        return true;
    }

    /** The night does not take him away: he has something that belongs to the player. */
    @Override
    public boolean comesOutAtNight() {
        return true;
    }

    @Override
    public void dropLoot() {
        dropMoney(new BanknoteUseCase(events()), REWARD_BILLS);
        dropItem(new RedPotionUseCase(events()));
        // The last one, on top of the others
        if (loaded) {
            dropItem(new SolarPanelUseCase(events()));
        }
    }
}
