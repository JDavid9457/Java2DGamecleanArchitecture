package domain.usecase.monster;

import java.util.List;
import java.util.function.Function;

import domain.model.game.Ammo;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.gateways.GameEvents;
import domain.model.geometry.Box;
import domain.usecase.entity.Surroundings;
import domain.usecase.item.AmmoBox;
import domain.usecase.item.Banknote;
import domain.usecase.item.CashBundle;
import domain.usecase.item.Cigarette;
import domain.usecase.item.Flashlight;
import domain.usecase.item.GrenadePack;
import domain.usecase.item.Gun;
import domain.usecase.item.MachineGun;
import domain.usecase.item.Medkit;
import domain.usecase.item.Phone;
import domain.usecase.item.Pistol;
import domain.usecase.item.RedPotion;
import domain.usecase.item.Rounds;
import domain.usecase.item.RoundsBox;
import domain.usecase.projectile.Bullet;
import domain.usecase.text.GameText;

/**
 * Patrols with a machine gun on its back. When it sees the player it stops,
 * raises the gun and fires bursts of bullets at them for as long as they stay
 * in its sight. When it falls, anyone can take its gun.
 */
public class Soldier extends Monster {

    private static final int STEPS = 8;
    /** Bullets in one burst. */
    public static final int BURST = 5;
    /** Frames between two bullets of a burst. */
    public static final int SHOT_FRAMES = 8;
    /** Frames of rest after each burst. */
    public static final int REST_FRAMES = 50;

    private static final String SPRITES = "monster/soldier";
    private static final String AIM_SPRITES = "monster/soldier_aim";
    private static final Sprite FALLEN = Sprite.tile("monster/soldier_fallen");
    private static final int AIM_SPRITE_TILES = 2;
    private static final int SPEED = 2;
    private static final int MAX_LIFE = 8;
    private static final int ATTACK = 1;
    private static final int BULLET_ATTACK = 2;
    private static final int DEFENSE = 1;
    private static final int EXP_REWARD = 7;
    private static final Box SOLID_AREA = new Box(10, 16, 28, 30);
    // It sees 7 tiles ahead, hears the player 2 tiles away, and looks for them 3 seconds
    private static final double SIGHT_TILES = 7;
    private static final double HEARING_TILES = 2;
    private static final int SEARCH_FRAMES = 3 * 60;
    // What a soldier may carry; one in four also carries a big pay: $200 to $1000 in $100 wads
    private static final LootTable LOOT = new LootTable()
            .add(4, AmmoBox::new)
            .add(3, Medkit::new)
            .add(3, LootTable.money(Banknote::new, 3, 1, RANDOM))
            .add(2, RedPotion::new)
            .add(1, Flashlight::new)
            .add(2, GrenadePack::new)
            .add(1, Pistol::new)
            .add(1, Phone::new)
            .add(2, LootTable.several(Cigarette::new, 4))
            .add(1, events -> new RoundsBox(events, Rounds.HOLLOW_POINT))
            .add(1, events -> new RoundsBox(events, Rounds.SHOCK))
            .jackpot(4, LootTable.money(CashBundle::new, 5, 2, RANDOM));

    private int shotsLeft = burst();
    private int framesToShot;

    public Soldier(Surroundings game) {
        this(game, MachineGun::new);
    }

    /**
     * @param game the place, not null
     * @param gun  makes the gun it carries, which it loses when it falls; not null
     */
    protected Soldier(Surroundings game, Function<GameEvents, Gun> gun) {
        super(game, new GunnerBrain(SIGHT_TILES, HEARING_TILES, SEARCH_FRAMES));
        name = GameText.SOLDIER;
        defaultSpeed = SPEED;
        speed = defaultSpeed;
        life().resetTo(MAX_LIFE);
        attack = ATTACK;
        defense = DEFENSE;
        exp = EXP_REWARD;
        solidArea = SOLID_AREA;
        look().useFigureSprites(SPRITES, STEPS);
        look().useAttackSprites(AIM_SPRITES, AIM_SPRITE_TILES);
        useDeath(new FallingDeath(FALLEN, gun, RANDOM));
    }

    /** @return how many bullets it fires in a row, &gt;= 1; always the same */
    protected int burst() {
        return BURST;
    }

    /** @return how long it rests after them, in frames; always the same */
    protected int restFrames() {
        return REST_FRAMES;
    }

    /** Stands still with the gun raised, facing the player, and fires its bursts. */
    @Override
    public void aimAtPrey() {
        facePrey();
        holdStill();
        attacking = true;
        if (framesToShot > 0) {
            framesToShot--;
            return;
        }
        fireProjectile(new Bullet(game, BULLET_ATTACK, 0));
        events().playSound(SoundId.GUNSHOT);
        shotsLeft--;
        framesToShot = shotsLeft > 0 ? SHOT_FRAMES : restFrames();
        if (shotsLeft == 0) {
            shotsLeft = burst();
        }
    }

    // The gun goes back; the next time it sees the player it fires at once
    @Override
    public void lowerWeapon() {
        attacking = false;
        shotsLeft = burst();
        framesToShot = 0;
    }

    @Override
    public void dropLoot() {
        dropFrom(LOOT);
        // Its gun is no use without bullets
        if (game.player().pouch().count(Ammo.BULLET) == 0) {
            dropItem(new AmmoBox(events()));
        }
    }

    @Override
    protected List<String> battleCries() {
        return GameText.SOLDIER_LINES.lines();
    }
}
