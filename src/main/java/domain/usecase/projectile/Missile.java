package domain.usecase.projectile;

import domain.model.pathfinding.GridPoint;
import domain.usecase.entity.Entity;
import domain.usecase.entity.Explosion;
import domain.usecase.entity.ParticleStyle;
import domain.usecase.entity.Projectile;
import domain.usecase.entity.Smoke;
import domain.usecase.entity.Surroundings;
import domain.usecase.text.GameText;
import domain.usecase.world.Refuge;

/**
 * A missile: not very fast, it leaves a trail of smoke and leans a little
 * towards the player it was fired at. It blows up wherever it ends.
 */
public class Missile extends Projectile {

    private static final String IMAGES = "projectile/missile";
    private static final int SPEED = 6;
    private static final int LIFETIME_FRAMES = 90;
    private static final int ATTACK = 5;
    private static final int BLAST = 10;
    private static final int SMOKE_EVERY = 4;
    private static final int LEANS_EVERY = 2;
    private static final int SPARKS = 0xFF8A2A; // orange

    private boolean ofThePlayer;
    private int frames;

    /** @param game where it flies, not null */
    public Missile(Surroundings game) {
        super(game);
        name = GameText.MISSILE;
        speed = SPEED;
        lifetimeFrames = LIFETIME_FRAMES;
        attack = ATTACK;
        alive = false;
        look().useWalkSprites(IMAGES);
    }

    @Override
    public void launchFrom(Entity user) {
        super.launchFrom(user);
        ofThePlayer = user.isOnPlayersSide();
        frames = 0;
    }

    /** One fired by a robot of the player hurts neither them nor their other robots. */
    @Override
    public boolean isOnPlayersSide() {
        return ofThePlayer;
    }

    @Override
    public void update() {
        frames++;
        if (!ofThePlayer && frames % LEANS_EVERY == 0) {
            leanTowardsThePlayer();
        }
        super.update();
        if (!isAlive()) {
            blowUp();
        } else if (frames % SMOKE_EVERY == 0) {
            game.world().particles.add(new Smoke(game, this));
        }
    }

    // Only sideways: it never turns round
    private void leanTowardsThePlayer() {
        int right = Integer.signum(game.player().worldX() - worldX());
        int down = Integer.signum(game.player().worldY() - worldY());
        moveBy(direction().dx() == 0 ? right : 0, direction().dy() == 0 ? down : 0);
    }

    // At the edge of a refuge it only goes out
    private void blowUp() {
        int tile = game.dimensions().tileSize();
        GridPoint here = Refuge.tileAt(tile, worldX() + tile / 2, worldY() + tile / 2);
        if (ofThePlayer) {
            Explosion.sparingThePlayer(game, this, BLAST);
        } else if (!Refuge.ANY.keepsAway(game.world().currentMap(), here)) {
            Explosion.at(game, this, BLAST);
        }
    }

    @Override
    protected boolean stopsAtWalls() {
        return true;
    }

    @Override
    public ParticleStyle getParticleStyle() {
        return ParticleStyle.smallSparks(SPARKS);
    }
}
