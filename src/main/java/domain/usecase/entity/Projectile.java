package domain.usecase.entity;

import java.util.Objects;

import domain.contracts.Surroundings;
import domain.model.character.Edge;
import domain.model.pathfinding.GridPoint;
import domain.model.validation.Preconditions;
import domain.usecase.world.CollisionChecker;
import domain.usecase.world.Refuge;

/** Something thrown or cast (fireball, rock) that flies straight until it hits or expires. */
public class Projectile extends Entity {

    // Frames the projectile flies before it disappears; set by each kind of projectile
    protected int lifetimeFrames;
    private int framesLeft;
    // Pixels it moves aside each frame (a pellet of a shotgun); 0 flies straight
    private int drift;

    private static final int ANIMATION_FRAMES = 12;

    private Entity user;

    public Projectile(Surroundings game) {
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
        this.worldX = user.worldX();
        this.worldY = user.worldY();
        this.direction = user.direction();
        this.alive = true;
        framesLeft = lifetimeFrames;
    }

    @Override
    public void update() {
        if (user.isOnPlayersSide()) {
            hitMonster();
            hitNpcIfItAffectsThem();
        } else {
            hitPlayer();
            hitAlly();
        }

        moveForward(direction);
        moveBy(direction.dy() * drift, direction.dx() * drift);
        stopAtWallIfItShould();
        stopAtRefuge();
        expireWhenLifeRunsOut();
        animateWalk(ANIMATION_FRAMES);
    }

    /**
     * Says how it flies: how far, and to which side it opens if it is one pellet of many.
     *
     * @param drift  pixels aside each frame; negative to the other side, 0 straight
     * @param frames how long it flies, &gt;= 1
     */
    void scatter(int drift, int frames) {
        this.drift = drift;
        this.lifetimeFrames = Preconditions.requirePositive(frames, "frames");
    }

    // A projectile of the player's side works on the first enemy it touches, and flies past their robots
    private void hitMonster() {
        if (!alive) {
            return;
        }
        int monsterIndex = game.collisionChecker().checkEntity(this, game.world().monsters,
                Entity::canBeShot);
        if (monsterIndex == CollisionChecker.NO_HIT) {
            return;
        }
        affectMonster(monsterIndex);
        generateParticle(this, game.world().monstersHere()[monsterIndex]);
        alive = false;
    }

    private void hitNpcIfItAffectsThem() {
        if (!alive || !affectsNpcs()) {
            return;
        }
        int npcIndex = game.collisionChecker().checkEntity(this, game.world().npcs);
        if (npcIndex == CollisionChecker.NO_HIT) {
            return;
        }
        Entity npc = game.world().npcsHere()[npcIndex];
        affectNpc(npc);
        generateParticle(this, npc);
        alive = false;
    }

    /**
     * What it does to the monster it hits (the one at that slot of the
     * current map). By default it hurts it.
     */
    protected void affectMonster(int monsterIndex) {
        game.player().combat().damageMonster(monsterIndex,
                new PlayerCombat.Hit(attack, knockBackPower, Impact.of(this, edge())));
    }

    /** @return how well it tears off each part of a body; by default it does not */
    protected Edge edge() {
        return Edge.BLUNT;
    }

    /** @return true if it also hits people (NPCs); by default it flies past them */
    protected boolean affectsNpcs() {
        return false;
    }

    /** What it does to a person it hits, if {@link #affectsNpcs()}. By default nothing. */
    protected void affectNpc(Entity npc) {
        // Most projectiles do nothing to people
    }

    // A monster's projectile hurts the player, or breaks against the shield
    private void hitPlayer() {
        boolean contactPlayer = game.collisionChecker().checkPlayer(this);
        if (game.player().isInvincible() || !contactPlayer) {
            return;
        }
        game.player().combat().takeHit(this);
        generateParticle(this, game.player());
        alive = false;
    }

    // It also stops at a robot on the player's side
    private void hitAlly() {
        if (!alive) {
            return;
        }
        int index = game.collisionChecker().checkEntity(this, game.world().monsters, Entity::isOnPlayersSide);
        if (index == CollisionChecker.NO_HIT) {
            return;
        }
        Entity ally = game.world().monstersHere()[index];
        game.player().combat().hurtAlly(ally, new PlayerCombat.Hit(attack, 0, Impact.of(this, edge())));
        generateParticle(this, ally);
        alive = false;
    }

    // A bullet, a stone or a bottle does not fly through walls, trees or rocks
    private void stopAtWallIfItShould() {
        if (!alive || !stopsAtWalls()) {
            return;
        }
        int tile = game.dimensions().tileSize();
        int col = Math.floorDiv(worldX + tile / 2, tile);
        int row = Math.floorDiv(worldY + tile / 2, tile);
        // It flies over water
        int map = game.world().currentMap();
        if (game.tileMap().isSolid(map, col, row) && !game.tileMap().isWater(map, col, row)) {
            alive = false;
        }
    }

    // What a monster throws does not fly into a refuge
    private void stopAtRefuge() {
        int tile = game.dimensions().tileSize();
        GridPoint here = Refuge.tileAt(tile, worldX + tile / 2, worldY + tile / 2);
        if (user.staysOutOfRefuges() && Refuge.ANY.shelters(game.world().currentMap(), here)) {
            alive = false;
        }
    }

    /** @return true if it stops at a solid tile; by default it flies over everything */
    protected boolean stopsAtWalls() {
        return false;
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
