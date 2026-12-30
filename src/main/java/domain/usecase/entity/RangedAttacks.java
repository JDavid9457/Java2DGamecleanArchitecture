package domain.usecase.entity;

import java.util.Map;

import domain.contracts.PlayerSurroundings;
import domain.contracts.Surroundings;
import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.model.text.GameText;
import domain.model.text.Wording;
import domain.usecase.item.Gun;
import domain.usecase.projectile.Beam;
import domain.usecase.projectile.Bottle;
import domain.usecase.projectile.Bullet;
import domain.usecase.projectile.ExplosiveBullet;
import domain.usecase.projectile.Grenade;
import domain.usecase.projectile.HollowPointBullet;
import domain.usecase.projectile.IncendiaryBullet;
import domain.usecase.projectile.Molotov;
import domain.usecase.projectile.ShockBullet;
import domain.usecase.projectile.Stone;

/** What the player shoots and throws: bullets, fireballs, stones and bottles. */
class RangedAttacks {

    /** Makes one shot: where it flies, how much it hurts and how far it pushes. */
    private interface Shot {
        Projectile fly(Surroundings game, int attack, int push);
    }

    private static final Map<Ammo, Shot> SHOTS = Map.of(Ammo.BULLET, Bullet::new, Ammo.BATTERY, Beam::new,
            Ammo.SHELL, Bullet::new, Ammo.HOLLOW_POINT, HollowPointBullet::new,
            Ammo.INCENDIARY, IncendiaryBullet::new, Ammo.EXPLOSIVE, ExplosiveBullet::new,
            Ammo.SHOCK, ShockBullet::new);
    private static final Map<Ammo, Wording> COMPLAINTS = Map.of(
            Ammo.BULLET, GameText.NO_BULLETS_LINES, Ammo.BATTERY, GameText.NO_CHARGE_LINES,
            Ammo.SHELL, GameText.NO_SHELLS_LINES);
    // A pellet opens this much more than the one before it
    private static final int PELLET_DRIFT = 2;

    private final PlayerSurroundings game;
    private final Player player;
    private final Stone stone;
    private final Bottle bottle;
    private final Grenade grenade;
    private final Molotov molotov;
    // Enter was used for something else, and it has not been let go since
    private boolean holdingFire;

    /**
     * @param game   the place where the shots fly, not null
     * @param player who shoots, not null
     */
    RangedAttacks(PlayerSurroundings game, Player player) {
        this.game = game;
        this.player = player;
        this.stone = new Stone(game);
        this.bottle = new Bottle(game);
        this.grenade = new Grenade(game);
        this.molotov = new Molotov(game);
    }

    /** Shoots or throws what the keys held ask for, if it can. Called once a frame, out of the water. */
    void update() {
        keepShootingIfAutomatic();
        tryLaunch(GameAction.SHOOT, player.projectile(), SoundId.BURNING);
        tryLaunch(GameAction.THROW, stone, SoundId.SWING_WEAPON);
        tryLaunch(GameAction.THROW_BOTTLE, bottle, SoundId.SWING_WEAPON);
        tryLaunch(GameAction.THROW_GRENADE, grenade, SoundId.SWING_WEAPON);
        tryLaunch(GameAction.THROW_MOLOTOV, molotov, SoundId.SWING_WEAPON);
    }

    /** Enter has been used to talk or to open something: an automatic weapon waits until the key is let go. */
    void holdFire() {
        holdingFire = true;
    }

    // Holding Enter with the machine gun: a new shot as soon as the last one's recoil ends
    private void keepShootingIfAutomatic() {
        boolean pressed = game.input().isHeld(GameAction.CONFIRM);
        holdingFire = holdingFire && pressed;
        boolean holding = pressed && !holdingFire && !player.isAttacking() && !player.guard().isUp();
        if (holding && player.equipment().weapon() instanceof Gun gun && gun.isAutomatic()) {
            shoot(gun, false);
        }
    }

    /**
     * One bullet (or battery charge) out of the pouch, flying the way the player faces; the
     * player shows the gun's recoil meanwhile. Without bullets nothing comes
     * out: a key press only makes the click of an empty gun and says so.
     *
     * @param gun        the gun in hand, not null
     * @param pressedNow true if the key has just been pressed, false if it is held
     */
    void shoot(Gun gun, boolean pressedNow) {
        Ammo round = player.belongings().loadedRound(gun);
        if (player.pouch().count(round) == 0) {
            if (pressedNow) {
                game.events().playSound(SoundId.DRY_FIRE);
                player.sayOneOf(COMPLAINTS.get(round).lines());
            }
            return;
        }
        player.pouch().use(round, 1);
        fire(gun, round);
        game.events().playSound(gun.currentSound());
        letItBeHeard(gun.noiseTiles());
        player.recoil();
    }

    // The main one first: with special rounds it is the one that burns, blows up or shocks
    private void fire(Gun gun, Ammo round) {
        Projectile main = SHOTS.get(round).fly(game, player.attack(), gun.knockBackPower());
        main.scatter(0, flightFrames(main, gun));
        player.fireProjectile(main);
        for (int i = 1; i <= gun.sidePellets(); i++) {
            firePellet(gun, i * PELLET_DRIFT);
            firePellet(gun, -i * PELLET_DRIFT);
        }
    }

    private int flightFrames(Projectile shot, Gun gun) {
        return Math.max(1, (int) Math.round(gun.rangeTiles() * game.dimensions().tileSize() / shot.speed()));
    }

    // Whoever hunts the player and is that near comes to see
    private void letItBeHeard(int tiles) {
        for (Entity monster : game.world().monstersHere()) {
            if (monster != null) {
                monster.hearShot(tiles);
            }
        }
    }

    private void firePellet(Gun gun, int drift) {
        Projectile pellet = SHOTS.get(gun.ammo()).fly(game, player.attack(), gun.knockBackPower());
        pellet.scatter(drift, flightFrames(pellet, gun));
        player.fireProjectile(pellet);
    }

    // One of each in the air at a time; all of them share the wait between shots
    private void tryLaunch(GameAction key, Projectile shot, SoundId sound) {
        boolean ready = !shot.isAlive() && player.isShotReady();
        boolean wanted = game.input().isHeld(key) && !player.guard().isUp();
        if (wanted && ready && shot.haveResource(player)) {
            player.fireProjectile(shot);
            shot.subtractResource(player);
            game.events().playSound(sound);
        }
    }
}
