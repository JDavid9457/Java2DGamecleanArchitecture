package domain.usecase.monster;

import java.util.List;
import java.util.function.Function;

import domain.model.game.Ammo;
import domain.model.game.SoundId;
import domain.model.game.Sprite;
import domain.model.game.gateway.GameEvents;
import domain.model.geometry.Box;
import domain.model.item.Muzzle;
import domain.model.item.Rounds;
import domain.model.text.GameText;
import domain.usecase.entity.gateway.Surroundings;
import domain.usecase.item.AmmoBoxUseCase;
import domain.usecase.item.BanknoteUseCase;
import domain.usecase.item.CashBundleUseCase;
import domain.usecase.item.CigaretteUseCase;
import domain.usecase.item.FlashlightUseCase;
import domain.usecase.item.GrenadePackUseCase;
import domain.usecase.item.GunUseCase;
import domain.usecase.item.MachineGunUseCase;
import domain.usecase.item.MedkitUseCase;
import domain.usecase.item.PhoneUseCase;
import domain.usecase.item.PistolUseCase;
import domain.usecase.item.RedPotionUseCase;
import domain.usecase.item.RoundsBoxUseCase;
import domain.usecase.projectile.BulletUseCase;

/**
 * Patrols with a machine gun on its back. When it sees the player it stops,
 * raises the gun and fires bursts of bullets at them for as long as they stay
 * in its sight. When it falls, anyone can take its gun.
 */
public class SoldierUseCase extends MonsterUseCase {

    private static final int STEPS = 8;
    /** Bullets in one burst. */
    public static final int BURST = 5;
    /** Frames between two bullets of a burst. */
    public static final int SHOT_FRAMES = 8;
    /** Frames of rest after each burst. */
    public static final int REST_FRAMES = 50;

    private static final String SPRITES = "monster/soldier";
    private static final String AIM_SPRITES = "monster/soldier_aim";
    private static final Muzzle MUZZLE = new Muzzle(37, 8, 49, 14);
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
    private static final LootTableUseCase LOOT = new LootTableUseCase()
            .add(4, AmmoBoxUseCase::new)
            .add(3, MedkitUseCase::new)
            .add(3, LootTableUseCase.money(BanknoteUseCase::new, 3, 1, RANDOM))
            .add(2, RedPotionUseCase::new)
            .add(1, FlashlightUseCase::new)
            .add(2, GrenadePackUseCase::new)
            .add(1, PistolUseCase::new)
            .add(1, PhoneUseCase::new)
            .add(2, LootTableUseCase.several(CigaretteUseCase::new, 4))
            .add(1, events -> new RoundsBoxUseCase(events, Rounds.HOLLOW_POINT))
            .add(1, events -> new RoundsBoxUseCase(events, Rounds.SHOCK))
            .jackpot(4, LootTableUseCase.money(CashBundleUseCase::new, 5, 2, RANDOM));

    private int shotsLeft = burst();
    private int framesToShot;

    public SoldierUseCase(Surroundings game) {
        this(game, MachineGunUseCase::new);
    }

    /**
     * @param game the place, not null
     * @param gun  makes the gun it carries, which it loses when it falls; not null
     */
    protected SoldierUseCase(Surroundings game, Function<GameEvents, GunUseCase> gun) {
        super(game, new GunnerBrainUseCase(SIGHT_TILES, HEARING_TILES, SEARCH_FRAMES));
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
        useDeath(new FallingDeathUseCase(FALLEN, gun, RANDOM));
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
    public Muzzle muzzle() {
        return MUZZLE;
    }

    @Override
    public void aimAtPrey() {
        facePrey();
        holdStill();
        attacking = true;
        if (framesToShot > 0) {
            framesToShot--;
            return;
        }
        fireProjectile(new BulletUseCase(game, BULLET_ATTACK, 0));
        emitSound(SoundId.GUNSHOT);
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
            dropItem(new AmmoBoxUseCase(events()));
        }
    }

    @Override
    protected List<String> battleCries() {
        return GameText.SOLDIER_LINES.lines();
    }
}
