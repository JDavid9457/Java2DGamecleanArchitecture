package domain.usecase.entity;

import java.util.Objects;

import domain.usecase.GameContext;
import domain.usecase.world.CollisionChecker;

/** Something thrown or cast (fireball, rock) that flies straight until it hits or expires. */
public class Projectile extends Entity {

    // Frames the projectile flies before it disappears; set by each kind of projectile
    protected int lifetimeFrames;
    private int framesLeft;

    private static final int ANIMATION_FRAMES = 12;

    private Entity user;

    public Projectile(GameContext game) {
        super(game);
    }

    /**
     * Starts the projectile at the user's position, facing the user's direction.
     *
     * @param user who throws it, not null
     * @throws NullPointerException if user is null
     */
    public void launchFrom(Entity user) {
        this.user = Objects.requireNonNull(user, "user");
        this.worldX = user.worldX;
        this.worldY = user.worldY;
        this.direction = user.direction;
        this.alive = true;
        framesLeft = lifetimeFrames;
    }

    @Override
    public void update() {
        if (user == game.player()) {
            hitMonster();
        } else {
            hitPlayer();
        }

        moveForward(direction);
        expireWhenLifeRunsOut();
        animateWalk(ANIMATION_FRAMES);
    }

    // A player's projectile damages the first monster it touches
    private void hitMonster() {
        int monsterIndex = game.collisionChecker.checkEntity(this, game.world.monsters);
        if (monsterIndex == CollisionChecker.NO_HIT) {
            return;
        }
        game.player().combat().damageMonster(monsterIndex, new PlayerCombat.Hit(attack, knockBackPower));
        generateParticle(user.projectile, game.world.monstersHere()[monsterIndex]);
        alive = false;
    }

    // A monster's projectile hurts the player, or breaks against the shield
    private void hitPlayer() {
        boolean contactPlayer = game.collisionChecker.checkPlayer(this);
        if (game.player().invincible || !contactPlayer) {
            return;
        }
        game.player().combat().takeHit(this);
        generateParticle(user.projectile, game.player());
        alive = false;
    }

    private void expireWhenLifeRunsOut() {
        framesLeft--;
        if (framesLeft <= 0) {
            alive = false;
        }
    }

    /** @return true if the user can pay the cost of throwing this projectile */
    public boolean haveResource(Entity user) {
        return false;
    }

    /** Takes the cost of throwing this projectile from the user. */
    public void subtractResource(Entity user) {
    }
}
