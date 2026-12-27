package domain.usecase.entity;

import java.util.List;
import java.util.Map;

import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.usecase.item.Gun;
import domain.usecase.projectile.Beam;
import domain.usecase.projectile.Bottle;
import domain.usecase.projectile.Bullet;
import domain.usecase.projectile.Grenade;
import domain.usecase.projectile.Molotov;
import domain.usecase.projectile.Stone;
import domain.usecase.text.GameText;

/** What the player shoots and throws: bullets, fireballs, stones and bottles. */
class RangedAttacks {

    /** Makes one shot: where it flies, how much it hurts and how far it pushes. */
    private interface Shot {
        Projectile fly(Surroundings game, int attack, int push);
    }

    private static final Map<Ammo, Shot> SHOTS = Map.of(Ammo.BULLET, Bullet::new, Ammo.BATTERY, Beam::new);
    private static final Map<Ammo, List<String>> COMPLAINTS = Map.of(
            Ammo.BULLET, GameText.NO_BULLETS_LINES, Ammo.BATTERY, GameText.NO_CHARGE_LINES);

    private final PlayerSurroundings game;
    private final Player player;
    private final Stone stone;
    private final Bottle bottle;
    private final Grenade grenade;
    private final Molotov molotov;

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

    // Holding Enter with the machine gun: a new shot as soon as the last one's recoil ends
    private void keepShootingIfAutomatic() {
        boolean holding = game.input().isHeld(GameAction.CONFIRM) && !player.isAttacking() && !player.guard().isUp();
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
        if (player.pouch().count(gun.ammo()) == 0) {
            if (pressedNow) {
                game.events().playSound(SoundId.DRY_FIRE);
                player.sayOneOf(COMPLAINTS.get(gun.ammo()));
            }
            return;
        }
        player.pouch().use(gun.ammo(), 1);
        player.fireProjectile(SHOTS.get(gun.ammo()).fly(game, player.attack(), gun.knockBackPower()));
        game.events().playSound(gun.shotSound());
        player.recoil();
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
