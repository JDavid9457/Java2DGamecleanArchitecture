package domain.usecase.entity;

import domain.model.game.Ammo;
import domain.model.game.GameAction;
import domain.model.game.SoundId;
import domain.usecase.item.Gun;
import domain.usecase.projectile.Bottle;
import domain.usecase.projectile.Bullet;
import domain.usecase.projectile.Stone;
import domain.usecase.text.GameText;

/** What the player shoots and throws: bullets, fireballs, stones and bottles. */
class RangedAttacks {

    private final PlayerSurroundings game;
    private final Player player;
    private final Stone stone;
    private final Bottle bottle;

    /**
     * @param game   the place where the shots fly, not null
     * @param player who shoots, not null
     */
    RangedAttacks(PlayerSurroundings game, Player player) {
        this.game = game;
        this.player = player;
        this.stone = new Stone(game);
        this.bottle = new Bottle(game);
    }

    /** Shoots or throws what the keys held ask for, if it can. Called once a frame, out of the water. */
    void update() {
        keepShootingIfAutomatic();
        tryLaunch(GameAction.SHOOT, player.projectile(), SoundId.BURNING);
        tryLaunch(GameAction.THROW, stone, SoundId.SWING_WEAPON);
        tryLaunch(GameAction.THROW_BOTTLE, bottle, SoundId.SWING_WEAPON);
    }

    // Holding Enter with the machine gun: a new shot as soon as the last one's recoil ends
    private void keepShootingIfAutomatic() {
        boolean holding = game.input().isHeld(GameAction.CONFIRM) && !player.isAttacking() && !player.guard().isUp();
        if (holding && player.equipment().weapon() instanceof Gun gun && gun.isAutomatic()) {
            shoot(gun, false);
        }
    }

    /**
     * One bullet out of the pouch, flying the way the player faces; the
     * player shows the gun's recoil meanwhile. Without bullets nothing comes
     * out: a key press only makes the click of an empty gun and says so.
     *
     * @param gun        the gun in hand, not null
     * @param pressedNow true if the key has just been pressed, false if it is held
     */
    void shoot(Gun gun, boolean pressedNow) {
        if (player.pouch().count(Ammo.BULLET) == 0) {
            if (pressedNow) {
                game.events().playSound(SoundId.DRY_FIRE);
                player.sayOneOf(GameText.NO_BULLETS_LINES);
            }
            return;
        }
        player.pouch().use(Ammo.BULLET, 1);
        player.fireProjectile(new Bullet(game, player.attack(), gun.knockBackPower()));
        game.events().playSound(SoundId.GUNSHOT);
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
