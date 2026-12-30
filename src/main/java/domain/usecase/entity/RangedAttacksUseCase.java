package domain.usecase.entity;

import java.util.Map;

import domain.usecase.entity.gateway.PlayerSurroundings;
import domain.usecase.entity.gateway.Surroundings;
import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.model.text.GameText;
import domain.model.text.gateway.WordingRepository;
import domain.usecase.item.GunUseCase;
import domain.usecase.projectile.BeamUseCase;
import domain.usecase.projectile.BottleUseCase;
import domain.usecase.projectile.BulletUseCase;
import domain.usecase.projectile.ExplosiveBulletUseCase;
import domain.usecase.projectile.GrenadeUseCase;
import domain.usecase.projectile.HollowPointBulletUseCase;
import domain.usecase.projectile.IncendiaryBulletUseCase;
import domain.usecase.projectile.MolotovUseCase;
import domain.usecase.projectile.ShockBulletUseCase;
import domain.usecase.projectile.StoneUseCase;

/** What the player shoots and throws: bullets, fireballs, stones and bottles. */
class RangedAttacksUseCase {

    /** Makes one shot: where it flies, how much it hurts and how far it pushes. */
    private interface Shot {
        ProjectileUseCase fly(Surroundings game, int attack, int push);
    }

    private static final Map<Ammo, Shot> SHOTS = Map.of(Ammo.BULLET, BulletUseCase::new, Ammo.BATTERY, BeamUseCase::new,
            Ammo.SHELL, BulletUseCase::new, Ammo.HOLLOW_POINT, HollowPointBulletUseCase::new,
            Ammo.INCENDIARY, IncendiaryBulletUseCase::new, Ammo.EXPLOSIVE, ExplosiveBulletUseCase::new,
            Ammo.SHOCK, ShockBulletUseCase::new);
    private static final Map<Ammo, WordingRepository> COMPLAINTS = Map.of(
            Ammo.BULLET, GameText.NO_BULLETS_LINES, Ammo.BATTERY, GameText.NO_CHARGE_LINES,
            Ammo.SHELL, GameText.NO_SHELLS_LINES);
    // A pellet opens this much more than the one before it
    private static final int PELLET_DRIFT = 2;

    private final PlayerSurroundings game;
    private final PlayerUseCase playerUseCase;
    private final StoneUseCase stoneUseCase;
    private final BottleUseCase bottleUseCase;
    private final GrenadeUseCase grenadeUseCase;
    private final MolotovUseCase molotovUseCase;
    // Enter was used for something else, and it has not been let go since
    private boolean holdingFire;

    /**
     * @param game          the place where the shots fly, not null
     * @param playerUseCase who shoots, not null
     */
    RangedAttacksUseCase(PlayerSurroundings game, PlayerUseCase playerUseCase) {
        this.game = game;
        this.playerUseCase = playerUseCase;
        this.stoneUseCase = new StoneUseCase(game);
        this.bottleUseCase = new BottleUseCase(game);
        this.grenadeUseCase = new GrenadeUseCase(game);
        this.molotovUseCase = new MolotovUseCase(game);
    }

    /** Shoots or throws what the keys held ask for, if it can. Called once a frame, out of the water. */
    void update() {
        keepShootingIfAutomatic();
        tryLaunch(GameAction.SHOOT, playerUseCase.projectile(), SoundId.BURNING);
        tryLaunch(GameAction.THROW, stoneUseCase, SoundId.SWING_WEAPON);
        tryLaunch(GameAction.THROW_BOTTLE, bottleUseCase, SoundId.SWING_WEAPON);
        tryLaunch(GameAction.THROW_GRENADE, grenadeUseCase, SoundId.SWING_WEAPON);
        tryLaunch(GameAction.THROW_MOLOTOV, molotovUseCase, SoundId.SWING_WEAPON);
    }

    /** Enter has been used to talk or to open something: an automatic weapon waits until the key is let go. */
    void holdFire() {
        holdingFire = true;
    }

    // Holding Enter with the machine gun: a new shot as soon as the last one's recoil ends
    private void keepShootingIfAutomatic() {
        boolean pressed = game.input().isHeld(GameAction.CONFIRM);
        holdingFire = holdingFire && pressed;
        boolean holding = pressed && !holdingFire && !playerUseCase.isAttacking() && !playerUseCase.guard().isUp();
        if (holding && playerUseCase.equipment().weapon() instanceof GunUseCase gunUseCase
                && gunUseCase.isAutomatic()) {
            shoot(gunUseCase, false);
        }
    }

    /**
     * One bullet (or battery charge) out of the pouch, flying the way the player faces; the
     * player shows the gun's recoil meanwhile. Without bullets nothing comes
     * out: a key press only makes the click of an empty gun and says so.
     *
     * @param gunUseCase the gun in hand, not null
     * @param pressedNow true if the key has just been pressed, false if it is held
     */
    void shoot(GunUseCase gunUseCase, boolean pressedNow) {
        Ammo round = playerUseCase.belongings().loadedRound(gunUseCase);
        if (playerUseCase.pouch().count(round) == 0) {
            if (pressedNow) {
                game.events().playSound(SoundId.DRY_FIRE);
                playerUseCase.sayOneOf(COMPLAINTS.get(round).lines());
            }
            return;
        }
        playerUseCase.pouch().use(round, 1);
        fire(gunUseCase, round);
        game.events().playSound(gunUseCase.currentSound());
        letItBeHeard(gunUseCase.noiseTiles());
        playerUseCase.recoil();
    }

    // The main one first: with special rounds it is the one that burns, blows up or shocks
    private void fire(GunUseCase gunUseCase, Ammo round) {
        ProjectileUseCase main = SHOTS.get(round).fly(game, playerUseCase.attack(), gunUseCase.knockBackPower());
        main.scatter(0, flightFrames(main, gunUseCase));
        playerUseCase.fireProjectile(main);
        for (int i = 1; i <= gunUseCase.sidePellets(); i++) {
            firePellet(gunUseCase, i * PELLET_DRIFT);
            firePellet(gunUseCase, -i * PELLET_DRIFT);
        }
    }

    private int flightFrames(ProjectileUseCase shot, GunUseCase gunUseCase) {
        return Math.max(1, (int) Math.round(gunUseCase.rangeTiles() * game.dimensions().tileSize() / shot.speed()));
    }

    // Whoever hunts the player and is that near comes to see
    private void letItBeHeard(int tiles) {
        for (EntityUseCase monster : game.world().monstersHere()) {
            if (monster != null) {
                monster.hearShot(tiles);
            }
        }
    }

    private void firePellet(GunUseCase gunUseCase, int drift) {
        ProjectileUseCase pellet = SHOTS.get(gunUseCase.ammo()).fly(game, playerUseCase.attack(), gunUseCase
                .knockBackPower());
        pellet.scatter(drift, flightFrames(pellet, gunUseCase));
        playerUseCase.fireProjectile(pellet);
    }

    // One of each in the air at a time; all of them share the wait between shots
    private void tryLaunch(GameAction key, ProjectileUseCase shot, SoundId sound) {
        boolean ready = !shot.isAlive() && playerUseCase.isShotReady();
        boolean wanted = game.input().isHeld(key) && !playerUseCase.guard().isUp();
        if (wanted && ready && shot.haveResource(playerUseCase)) {
            playerUseCase.fireProjectile(shot);
            shot.subtractResource(playerUseCase);
            game.events().playSound(sound);
        }
    }
}
